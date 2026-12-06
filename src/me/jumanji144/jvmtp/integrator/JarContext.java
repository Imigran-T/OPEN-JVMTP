package me.jumanji144.jvmtp.integrator;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;

public class JarContext {

    private final Set<ClassNode> classes = ConcurrentHashMap.newKeySet();

    private final Set<Resource> resources = ConcurrentHashMap.newKeySet();

    public static JarContext fromFile(File file) throws IOException {
        JarContext context = new JarContext();
        try (JarFile jarFile = new JarFile(file)) {
            Enumeration<JarEntry> entries = jarFile.entries();
            while (entries.hasMoreElements()) {
                JarEntry entry = entries.nextElement();
                if (lambda$fromFile$0(entry)) {
                    lambda$fromFile$1(jarFile, context, entry);
                }
            }
        }
        return context;
    }

    public static void applyPostProcessing(ClassNode classNode, ClassWriter classWriter) {
        classNode.accept(classWriter);
    }

    public void write(OutputStream output) throws IOException {
        Map<String, ClassNode> classNames = new LinkedHashMap<>();
        Map<String, byte[]> classBytes = new LinkedHashMap<>();
        for (ClassNode classNode : classes) {
            lambda$write$2(classNames, classBytes, classNode);
        }
        try (JarOutputStream jarOutput = new JarOutputStream(output)) {
            for (Map.Entry<String, byte[]> entry : classBytes.entrySet()) {
                JarEntry jarEntry = new JarEntry(entry.getKey() + ".class");
                jarOutput.putNextEntry(jarEntry);
                jarOutput.write(entry.getValue());
                jarOutput.closeEntry();
            }
            for (Resource resource : resources) {
                JarEntry jarEntry = new JarEntry(resource.name());
                jarOutput.putNextEntry(jarEntry);
                jarOutput.write(resource.data());
                jarOutput.closeEntry();
            }
        }
    }

    public Set<ClassNode> getClasses() {
        return classes;
    }

    public ClassNode getClass(String className) {
        String internalName = className.replace('.', '/');
        for (ClassNode classNode : classes) {
            if (internalName.equals(classNode.name)) {
                return classNode;
            }
        }
        return null;
    }

    public Set<Resource> getResources() {
        return resources;
    }

    private static void lambda$write$2(Map classNames, Map classBytes, ClassNode classNode) {
        ClassWriter classWriter = new ClassWriter(0);
        classNode.accept(classWriter);
        classNames.put(classNode.name, classNode);
        classBytes.put(classNode.name, classWriter.toByteArray());
    }

    private static void lambda$fromFile$1(JarFile jarFile, JarContext context, JarEntry entry) {
        try (java.io.InputStream input = jarFile.getInputStream(entry)) {
            byte[] bytes = input.readAllBytes();
            if (entry.getName().endsWith(".class")) {
                ClassNode classNode = new ClassNode();
                new ClassReader(bytes).accept(classNode, 0);
                context.classes.add(classNode);
            } else {
                context.resources.add(new Resource(entry.getName(), bytes));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean lambda$fromFile$0(JarEntry entry) {
        return !entry.isDirectory();
    }

    public static final class Resource {
        private final String name;
        private final byte[] data;

        public Resource(String name, byte[] bytes) {
            this.name = name;
            this.data = bytes;
        }

        @Override
        public final String toString() {
            return "Resource{name='" + name + "', data.length=" + data.length + "}";
        }

        @Override
        public final int hashCode() {
            return 31 * name.hashCode() + Arrays.hashCode(data);
        }

        @Override
        public final boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Resource)) {
                return false;
            }
            Resource that = (Resource) other;
            return name.equals(that.name) && Arrays.equals(data, that.data);
        }

        public String name() {
            return name;
        }

        public byte[] data() {
            return data;
        }
    }
}
