package me.jumanji144.jvmtp.process;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.zip.CRC32;
import me.jumanji144.jvmtp.config.Configuration;
import me.jumanji144.jvmtp.integrator.JarContext;
import me.jumanji144.jvmtp.process.codegen.Cache;
import me.jumanji144.jvmtp.util.Platform;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

public class JarProcessor {
    public static final String LICENSE_INFO_RESOURCE = "META-INF/jvmtp-license.txt";

    public static void processJar(JarContext context, Configuration config) throws IOException {
        stripLicenseToolClasses(context);
        stripPreviousArtifacts(context);
        Map<String, byte[]> classBytes = serializeClasses(context, context.getClasses());
        Path buildFolder = config.buildFolder();
        String buildId = config.getString(Configuration.Keys.COMPILER_BUILD, "default");
        Map<Platform, Path> resources = new LinkedHashMap<Platform, Path>();
        List<Platform> platforms = config.targetPlatforms();
        if (buildFolder != null && platforms != null) {
            for (Platform platform : platforms) {
                resources.put(platform, buildFolder.resolve(platform.getName() + "." + platform.libraryExtension()));
            }
        }
        Path outputJar = buildFolder == null ? Paths.get("protected.jar") : buildFolder.resolve("protected.jar");
        buildAllRelease(context, classBytes, resources, outputJar, buildId, config.obfuscationEnabled(), config.packerEnabled());
    }

    private static String allocateClassFileBaseName(ClassNode classNode, Map<ClassNode, String> usedNames) {
        String name = classNode.name;
        int slash = name.lastIndexOf('/');
        String base = slash >= 0 ? name.substring(slash + 1) : name;
        String candidate = base;
        int counter = 1;
        while (usedNames.containsValue(candidate)) {
            candidate = base + "_" + counter;
            counter++;
        }
        usedNames.put(classNode, candidate);
        return candidate;
    }

    private static void stripLicenseToolClasses(JarContext context) {
        context.getClasses().removeIf(JarProcessor::lambda$stripLicenseToolClasses$1);
        context.getResources().removeIf(JarProcessor::lambda$stripLicenseToolClasses$2);
    }

    private static void stripPreviousArtifacts(JarContext context) {
        Set<ClassNode> classes = context.getClasses();
        classes.removeIf(JarProcessor::lambda$stripPreviousArtifacts$5);
        for (ClassNode classNode : classes) {
            if (classNode.fields != null) {
                classNode.fields.removeIf(JarProcessor::lambda$stripPreviousArtifacts$3);
            }
            if (classNode.methods != null) {
                classNode.methods.removeIf(JarProcessor::lambda$stripPreviousArtifacts$4);
            }
        }
        context.getResources().removeIf(JarProcessor::lambda$stripPreviousArtifacts$6);
    }

    private static void applyPostProcessing(ClassNode classNode, ClassWriter classWriter) {
        classNode.accept(classWriter);
    }

    private static Map<String, byte[]> serializeClasses(JarContext context, Set<ClassNode> classes) {
        Map<String, byte[]> result = new LinkedHashMap<String, byte[]>();
        Map<ClassNode, String> usedNames = new LinkedHashMap<ClassNode, String>();
        for (ClassNode classNode : classes) {
            String baseName = allocateClassFileBaseName(classNode, usedNames);
            ClassWriter writer = new ClassWriter(0);
            applyPostProcessing(classNode, writer);
            result.put(baseName + ".class", writer.toByteArray());
        }
        return result;
    }

    private static void buildPlatformRelease(JarContext context, Map<String, byte[]> classBytes, Path outputJar, Platform platform, Path nativeDir, String buildId, boolean flag, boolean flag2) throws IOException {
        Map<Platform, Path> resources = new LinkedHashMap<Platform, Path>();
        resources.put(platform, nativeDir);
        try (JarOutputStream jarOut = new JarOutputStream(Files.newOutputStream(outputJar))) {
            writeSerializedClasses(jarOut, classBytes);
            writeResourcesAndNative(jarOut, context, resources, buildId, flag, flag2);
        }
    }

    private static void buildAllRelease(JarContext context, Map<String, byte[]> classBytes, Map<Platform, Path> resources, Path outputJar, String buildId, boolean flag, boolean flag2) throws IOException {
        try (JarOutputStream jarOut = new JarOutputStream(Files.newOutputStream(outputJar))) {
            writeSerializedClasses(jarOut, classBytes);
            writeResourcesAndNative(jarOut, context, resources, buildId, flag, flag2);
        }
    }

    private static void writeResourcesAndNative(JarOutputStream jarOut, JarContext context, Map<Platform, Path> resources, String buildId, boolean flag, boolean flag2) throws IOException {
        for (JarContext.Resource resource : context.getResources()) {
            writeDeflatedEntry(jarOut, resource.name(), resource.data());
        }
        if (buildId != null && !buildId.isEmpty()) {
            writeDeflatedEntry(jarOut, LICENSE_INFO_RESOURCE, buildId.getBytes(StandardCharsets.UTF_8));
        }
        if (resources != null) {
            for (Map.Entry<Platform, Path> entry : resources.entrySet()) {
                Platform platform = entry.getKey();
                Path libPath = entry.getValue();
                String fileName = libPath.getFileName().toString();
                String entryName = "lib/" + platform.getName() + "/" + fileName;
                writeNativeLib(jarOut, libPath, platform, entryName);
            }
        }
    }

    private static void writeSerializedClasses(JarOutputStream jarOut, Map<String, byte[]> classBytes) throws IOException {
        for (Map.Entry<String, byte[]> entry : classBytes.entrySet()) {
            writeDeflatedEntry(jarOut, entry.getKey(), entry.getValue());
        }
    }

    private static void writeDeflatedEntry(JarOutputStream jarOut, String entryName, byte[] bytes) throws IOException {
        JarEntry entry = new JarEntry(entryName);
        entry.setMethod(JarEntry.DEFLATED);
        jarOut.putNextEntry(entry);
        if (bytes != null) {
            jarOut.write(bytes);
        }
        jarOut.closeEntry();
    }

    private static void writeStoredEntry(JarOutputStream jarOut, String entryName, byte[] bytes) throws IOException {
        int length = bytes == null ? 0 : bytes.length;
        CRC32 crc = new CRC32();
        if (bytes != null) {
            crc.update(bytes);
        }
        JarEntry entry = new JarEntry(entryName);
        entry.setMethod(JarEntry.STORED);
        entry.setSize(length);
        entry.setCompressedSize(length);
        entry.setCrc(crc.getValue());
        jarOut.putNextEntry(entry);
        if (bytes != null) {
            jarOut.write(bytes);
        }
        jarOut.closeEntry();
    }

    private static void writeNativeLib(JarOutputStream jarOut, Path libPath, Platform platform, String entryName) throws IOException {
        byte[] data = Files.readAllBytes(libPath);
        String name = entryName;
        if (name == null || name.isEmpty()) {
            name = "lib/" + platform.getName() + "/" + libPath.getFileName().toString();
        }
        writeStoredEntry(jarOut, name, data);
    }

    static String buildHotspotOnlyGuard(boolean flag, boolean flag2, boolean flag3, boolean flag4, boolean flag5) {
        StringBuilder guard = new StringBuilder("hotspot-only:");
        guard.append(flag ? '1' : '0');
        guard.append(flag2 ? '1' : '0');
        guard.append(flag3 ? '1' : '0');
        guard.append(flag4 ? '1' : '0');
        guard.append(flag5 ? '1' : '0');
        return guard.toString();
    }

    private static String generateRegistrationCode(Map<ClassNode, List<MethodNode>> classBytes, Map<ClassNode, String> resources, Cache cache, String loaderName, String storeName, String buildId, boolean flag, boolean flag2, boolean flag3, boolean flag4, String nativeSuffix) {
        StringBuilder code = new StringBuilder();
        code.append(loaderName == null ? "" : loaderName);
        code.append(':');
        code.append(storeName == null ? "" : storeName);
        code.append(':');
        code.append(buildId == null ? "" : buildId);
        int accumulator = 0x811C9DC5;
        if (classBytes != null) {
            for (Map.Entry<ClassNode, List<MethodNode>> entry : classBytes.entrySet()) {
                String key = entry.getKey().name == null ? "" : entry.getKey().name;
                for (int i = 0; i < key.length(); i++) {
                    accumulator = (accumulator ^ key.charAt(i)) * 16777619;
                }
                List<MethodNode> methods = entry.getValue();
                if (methods != null) {
                    accumulator = accumulator * 31 + methods.size();
                }
            }
        }
        if (resources != null) {
            for (String value : resources.values()) {
                if (value != null) {
                    for (int i = 0; i < value.length(); i++) {
                        accumulator = (accumulator ^ value.charAt(i)) * 16777619;
                    }
                }
            }
        }
        if (cache != null) {
            String pool = cache.generateCacheSource(false);
            if (pool != null) {
                accumulator = accumulator * 31 + pool.length();
            }
        }
        int bits = (flag ? 1 : 0) | ((flag2 ? 1 : 0) << 1) | ((flag3 ? 1 : 0) << 2) | ((flag4 ? 1 : 0) << 3);
        accumulator ^= bits;
        code.append('-');
        code.append(Integer.toHexString(accumulator));
        code.append(nativeSuffix == null ? "" : nativeSuffix);
        return code.toString();
    }

    private static String emitPackerKeyHeader(int[] values) {
        if (values == null || values.length == 0) {
            return "";
        }
        StringBuilder header = new StringBuilder("PACKER:");
        int accumulator = 0x811C9DC5;
        for (int value : values) {
            int mixed = Integer.rotateLeft(value ^ 0x9E3779B9, 7);
            accumulator = (accumulator ^ mixed) * 16777619;
            header.append(Character.forDigit((value >>> 4) & 0xF, 16));
            header.append(Character.forDigit(value & 0xF, 16));
        }
        header.append(':');
        header.append(Integer.toUnsignedString(accumulator, 36));
        return header.toString();
    }

    private static int packerPadByte(int index, int index2) {
        int left = index & 0xFF;
        int right = index2 & 0xFF;
        int mixed = (left * 0x9E3779B1 + right * 0x85EBCA77) & 0xFFFFFFFF;
        mixed ^= mixed >>> 16;
        mixed *= 0x7FEB352D;
        mixed ^= mixed >>> 15;
        return mixed & 0xFF;
    }

    private static boolean lambda$stripPreviousArtifacts$6(JarContext.Resource jarContext) {
        String name = jarContext.name();
        return name != null && (name.contains("jvmtp-artifact") || name.endsWith(".jvmtp.tmp"));
    }

    private static boolean lambda$stripPreviousArtifacts$5(ClassNode classNode) {
        String name = classNode.name;
        return name != null && (name.startsWith("jvmtp/generated/") || name.contains("$JvmtpInjected$"));
    }

    private static boolean lambda$stripPreviousArtifacts$4(MethodNode methodNode) {
        String name = methodNode.name;
        return name != null && name.startsWith("__jvmtp");
    }

    private static boolean lambda$stripPreviousArtifacts$3(FieldNode field) {
        String name = field.name;
        return name != null && name.startsWith("__jvmtp");
    }

    private static boolean lambda$stripLicenseToolClasses$2(JarContext.Resource jarContext) {
        String name = jarContext.name();
        return name != null && name.startsWith("META-INF/jvmtp-license");
    }

    private static boolean lambda$stripLicenseToolClasses$1(ClassNode classNode) {
        String name = classNode.name;
        return name != null && (name.contains("LicenseTool") || name.endsWith("/LicenseInfo"));
    }

    private static boolean lambda$processJar$0(ClassNode classNode, MethodNode methodNode) {
        String name = methodNode.name;
        return name != null && (name.startsWith("__jvmtp") || name.contains("$jvmtp$"));
    }
}
