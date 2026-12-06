package me.jumanji144.jvmtp.compile;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import me.jumanji144.jvmtp.compile.CompilerException;
import me.jumanji144.jvmtp.compile.SourceCompiler;
import me.jumanji144.jvmtp.config.OptimizationLevel;
import me.jumanji144.jvmtp.util.Platform;

public class ZigCompiler
implements SourceCompiler {
    private static final String ZIG_VERSION = "0.13.0";
    private Path executable;
    private final List<Path> includePaths = new ArrayList<Path>();
    private final List<String> extraArgs = new ArrayList<String>();
    private List<Path> extraLinkInputs = new ArrayList<Path>();
    private boolean stripSymbols = false;
    private boolean generateMapFile = false;
    private boolean exportAllSymbols = false;
    private OptimizationLevel optimizationLevel = OptimizationLevel.O2;
    private boolean aggressiveInline = false;
    private boolean fastMath = false;
    private boolean enableLto = false;
    private boolean enableIcf = false;
    private boolean enableSectionGc = true;
    private String cpuTarget = null;
    private Path androidNdk = null;
    private int androidApiLevel = 21;

    @Override
    public void compile(Path sourceDir, Path buildDir, Platform platform) throws CompilerException {
        ensureDownloaded();
        Path unity = writeUnitySource(List.of(sourceDir), buildDir.resolve("unity.cpp"), platform);
        List<String> args = new ArrayList<String>();
        addDriver(args, platform);
        args.add("build-obj");
        args.add(unity.toString());
        addTargetFlags(args, platform);
        addIncludePaths(args);
        addOptimizationFlags(args);
        addAggressiveCompileToggles(args, platform);
        args.addAll(extraArgs);
        args.add("-fno-emit-bin");
        args.add("-O" + optimizationOrdinal());
        args.add("-o");
        args.add(buildDir.resolve(sourceDir.getFileName().toString() + ".o").toString());
        runProcessWithProgress(args, buildDir, List.of(unity), platform);
    }

    @Override
    public Path download(Path targetDir, String url, Platform platform) throws IOException {
        Files.createDirectories(targetDir);
        String name = isAndroid(platform) ? "zig-android.tar.xz" : "zig-" + zigHostTag() + ".tar.xz";
        Path archive = targetDir.resolve(name);
        String location = url.endsWith("/") ? url + name : url + "/" + name;
        try (InputStream in = new URL(location).openStream()) {
            Files.copy(in, archive, StandardCopyOption.REPLACE_EXISTING);
        }
        if (name.endsWith(".zip")) {
            extractZip(archive, targetDir);
        } else if (name.endsWith(".tar.xz")) {
            extractTarXz(archive, targetDir);
        }
        return executablePath(targetDir);
    }

    @Override
    public Path executablePath(Path path2) {
        String name = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("windows") ? "zig.exe" : "zig";
        Path candidate = path2.resolve(name);
        if (Files.isRegularFile(candidate)) {
            return candidate;
        }
        Path nested = path2.resolve("zig").resolve("zig");
        if (Files.isRegularFile(nested)) {
            return nested;
        }
        return candidate;
    }

    @Override
    public void link(List<Path> items, Path outputPath, Platform platform) throws CompilerException {
        ensureDownloaded();
        List<String> args = new ArrayList<String>();
        addDriver(args, platform);
        args.add("build-exe");
        for (Path item : items) {
            args.add(item.toString());
        }
        addTargetFlags(args, platform);
        addLinkerOptimizationFlags(args, platform);
        addMapFileFlag(args, outputPath, platform);
        if (stripSymbols) {
            args.add("-fstrip");
        }
        if (exportAllSymbols) {
            args.add("-rdynamic");
        }
        for (Path input : extraLinkInputs) {
            args.add(input.toString());
        }
        args.add("-femit-bin=" + outputPath.toString());
        runProcessWithProgress(args, outputPath.getParent(), items, platform);
    }

    @Override
    public void compileAndLink(List<Path> items, Path outputPath, Platform platform) throws CompilerException {
        Path unity = writeUnitySource(items, outputPath.resolveSibling("unity.cpp"), platform);
        Path object = outputPath.resolveSibling("unity.o");
        compile(unity, object, platform);
        link(List.of(object), outputPath, platform);
    }

    @Override
    public void additionalCompileArgs(List<String> items) {
        extraArgs.addAll(items);
    }

    @Override
    public void addIncludePath(Path path2) {
        includePaths.add(path2);
    }

    @Override
    public void setLinkInputs(List<Path> items) {
        extraLinkInputs = new ArrayList<Path>(items);
    }

    @Override
    public void setStripSymbols(boolean flag) {
        this.stripSymbols = flag;
    }

    @Override
    public void setGenerateMapFile(boolean flag) {
        this.generateMapFile = flag;
    }

    @Override
    public void setExportAllSymbols(boolean flag) {
        this.exportAllSymbols = flag;
    }

    @Override
    public void setOptimizationLevel(OptimizationLevel level) {
        this.optimizationLevel = level;
    }

    @Override
    public void setAggressiveInline(boolean flag) {
        this.aggressiveInline = flag;
    }

    public void setFastMath(boolean flag) {
        this.fastMath = flag;
    }

    public void setEnableLto(boolean flag) {
        this.enableLto = flag;
    }

    public void setEnableIcf(boolean flag) {
        this.enableIcf = flag;
    }

    public void setEnableSectionGc(boolean flag) {
        this.enableSectionGc = flag;
    }

    public void setCpuTarget(String cpu) {
        this.cpuTarget = cpu;
    }

    public void setAndroidNdk(Path ndkPath) {
        this.androidNdk = ndkPath;
    }

    public void setAndroidApiLevel(int index) {
        this.androidApiLevel = index;
    }

    private static boolean isAndroid(Platform platform) {
        return platform == Platform.ANDROID_AARCH64
                || platform == Platform.ANDROID_ARM
                || platform == Platform.ANDROID_X86
                || platform == Platform.ANDROID_X64;
    }

    private boolean useNdkClang(Platform platform) {
        return isAndroid(platform) && androidNdk != null;
    }

    private void requireNdkFor(Platform platform, Path ndkPath) throws CompilerException {
        if (!isAndroid(platform)) {
            return;
        }
        if (ndkPath == null || !Files.isDirectory(ndkPath)) {
            throw new CompilerException(ndkPath, "Android NDK path is not set or does not exist", null);
        }
    }

    private void addDriver(List<String> items, Platform platform) {
        if (useNdkClang(platform)) {
            items.add(ndkClangxx().toString());
        } else {
            items.add(executable.toString());
        }
    }

    private void addTargetFlags(List<String> items, Platform platform) {
        items.add("-target");
        items.add(zigTarget(platform));
        String cpu = resolveCpuTarget(platform);
        if (cpu != null && !cpu.isEmpty()) {
            items.add("-mcpu=" + cpu);
        }
        if (isAndroid(platform)) {
            items.add("--sysroot=" + androidNdk.resolve("toolchains").resolve("llvm").resolve("sysroot").toString());
        }
    }

    private Path ndkClangxx() {
        Path toolchains = androidNdk.resolve("toolchains").resolve("llvm").resolve("prebuilt").resolve(ndkHostTag());
        Path compiler = toolchains.resolve("bin").resolve("clang++");
        return compiler;
    }

    private static String ndkHostTag() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        if (os.contains("windows")) {
            return "windows-x86_64";
        }
        if (os.contains("mac")) {
            return arch.contains("aarch64") || arch.contains("arm") ? "darwin-aarch64" : "darwin-x86_64";
        }
        return arch.contains("aarch64") || arch.contains("arm") ? "linux-aarch64" : "linux-x86_64";
    }

    private static String androidLlvmTarget(Platform platform) {
        int api = 21;
        switch (platform) {
            case ANDROID_AARCH64:
                return "aarch64-linux-android" + api;
            case ANDROID_ARM:
                return "armv7-linux-android" + api;
            case ANDROID_X86:
                return "i686-linux-android" + api;
            case ANDROID_X64:
                return "x86_64-linux-android" + api;
            default:
                return "";
        }
    }

    private static String zigTarget(Platform platform) {
        switch (platform) {
            case WINDOWS_X64:
                return "x86_64-windows-gnu";
            case WINDOWS_AARCH64:
                return "aarch64-windows-gnu";
            case LINUX_X64:
                return "x86_64-linux-gnu";
            case LINUX_AARCH64:
                return "aarch64-linux-gnu";
            case MACOS_X64:
                return "x86_64-macos-none";
            case MACOS_AARCH64:
                return "aarch64-macos-none";
            case ANDROID_AARCH64:
                return "aarch64-linux-android";
            case ANDROID_ARM:
                return "arm-linux-android";
            case ANDROID_X86:
                return "x86-linux-android";
            case ANDROID_X64:
                return "x86_64-linux-android";
            default:
                return "";
        }
    }

    private static boolean ltoSupported(Platform platform) {
        return !isAndroid(platform);
    }

    private Path writeUnitySource(List<Path> items, Path outputPath, Platform platform) throws CompilerException {
        StringBuilder content = new StringBuilder();
        for (Path item : items) {
            content.append("#include ");
            content.append('"');
            content.append(lambda$writeUnitySource$2(item));
            content.append("\"\n");
        }
        try {
            Path parent = outputPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(outputPath, content.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new CompilerException(outputPath, "Failed to write unity source", e);
        }
        return outputPath;
    }

    private void addAggressiveCompileToggles(List<String> items, Platform platform) {
        if (!aggressiveInline) {
            return;
        }
        items.add("-fno-omit-frame-pointer");
        items.add("-fno-stack-protector");
        items.add("-fno-stack-check");
        items.add("-fno-sanitize=all");
        items.add("-fno-builtin");
    }

    private String resolveCpuTarget(Platform platform) {
        if (cpuTarget != null && !cpuTarget.isEmpty()) {
            return cpuTarget;
        }
        switch (platform) {
            case WINDOWS_X64:
            case LINUX_X64:
            case MACOS_X64:
            case ANDROID_X64:
                return "x86_64";
            case WINDOWS_AARCH64:
            case LINUX_AARCH64:
            case MACOS_AARCH64:
            case ANDROID_AARCH64:
                return "aarch64";
            case ANDROID_ARM:
                return "arm";
            case ANDROID_X86:
                return "x86";
            default:
                return "";
        }
    }

    private void addLinkerOptimizationFlags(List<String> items, Platform platform) {
        if (enableLto && ltoSupported(platform)) {
            items.add("-flto");
        }
        if (enableIcf) {
            items.add("--icf=all");
        }
        if (enableSectionGc) {
            items.add("-fdata-sections");
            items.add("-ffunction-sections");
            items.add("--gc-sections");
        }
        if (fastMath) {
            items.add("-ffast-math");
        }
    }

    private void addMapFileFlag(List<String> items, Path path2, Platform platform) {
        if (!generateMapFile) {
            return;
        }
        Path map = path2.resolveSibling(path2.getFileName().toString() + ".map");
        if (isAndroid(platform)) {
            items.add("-Wl,-Map," + map.toString());
        } else if (platform == Platform.WINDOWS_X64 || platform == Platform.WINDOWS_AARCH64) {
            items.add("/MAP:" + map.toString());
        } else {
            items.add("-Wl,-Map," + map.toString());
        }
    }

    private void ensureDownloaded() {
        if (executable != null && Files.isRegularFile(executable)) {
            return;
        }
        Path base = Path.of(System.getProperty("java.io.tmpdir"), "jvmtp-zig-" + ZIG_VERSION);
        try {
            executable = download(base, "https:" + "/" + "/ziglang.org/download/" + ZIG_VERSION, Platform.current());
        } catch (IOException e) {
            throw new CompilerException(base, "Failed to download Zig toolchain", e);
        }
    }

    private static void extractTarXz(Path archivePath, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        List<String> command = List.of("tar", "-xJf", archivePath.toString(), "-C", targetDir.toString());
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.redirectErrorStream(true);
        Process process = builder.start();
        try (InputStream in = process.getInputStream()) {
            in.transferTo(System.out);
        }
        try {
            int code = process.waitFor();
            if (code != 0) {
                throw new IOException("tar extraction failed with exit code " + code);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("tar extraction interrupted", e);
        }
    }

    private static void extractZip(Path archivePath, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        try (ZipInputStream in = new ZipInputStream(Files.newInputStream(archivePath))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                Path resolved = targetDir.resolve(entry.getName()).normalize();
                if (!resolved.startsWith(targetDir)) {
                    continue;
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(resolved);
                } else {
                    Path parent = resolved.getParent();
                    if (parent != null) {
                        Files.createDirectories(parent);
                    }
                    Files.copy(in, resolved, StandardCopyOption.REPLACE_EXISTING);
                }
                in.closeEntry();
            }
        }
    }

    private void runProcessWithProgress(List<String> items, Path workingDir, List<Path> items2, Platform platform) throws CompilerException {
        if (!items.isEmpty()) {
            items.set(0, executable.toString());
        }
        runProcess(items, workingDir);
    }

    private void runProcess(List<String> items, Path workingDir) throws CompilerException {
        ProcessBuilder builder = new ProcessBuilder(items);
        if (workingDir != null) {
            builder.directory(workingDir.toFile());
        }
        builder.redirectErrorStream(true);
        try {
            Process process = builder.start();
            try (InputStream in = process.getInputStream()) {
                in.transferTo(System.out);
            }
            int code = process.waitFor();
            if (code != 0) {
                throw new CompilerException(workingDir, String.join(" ", items), null);
            }
        } catch (IOException e) {
            throw new CompilerException(workingDir, String.join(" ", items), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CompilerException(workingDir, String.join(" ", items), e);
        }
    }

    private static String lambda$writeUnitySource$2(Path path) {
        return path.toString();
    }

    private static String lambda$compileAndLink$1(Path path) {
        return path.toString();
    }

    private static String lambda$link$0(Path path) {
        return path.toString();
    }

    private int optimizationOrdinal() {
        switch (optimizationLevel) {
            case O0:
                return 0;
            case O1:
                return 1;
            case O2:
                return 2;
            case O3:
                return 3;
            case SIZE:
                return 4;
            default:
                return 2;
        }
    }

    private void addIncludePaths(List<String> items) {
        for (Path include : includePaths) {
            items.add("-I" + include.toString());
        }
    }

    private void addOptimizationFlags(List<String> items) {
        switch (optimizationLevel) {
            case O0:
                items.add("-O0");
                break;
            case O1:
                items.add("-O1");
                break;
            case O2:
                items.add("-O2");
                break;
            case O3:
                items.add("-O3");
                break;
            case SIZE:
                items.add("-Osz");
                break;
            default:
                items.add("-O2");
                break;
        }
    }

    private static String zigHostTag() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        if (os.contains("windows")) {
            return "x86_64-windows";
        }
        if (os.contains("mac")) {
            return arch.contains("aarch64") || arch.contains("arm") ? "aarch64-macos" : "x86_64-macos";
        }
        return arch.contains("aarch64") || arch.contains("arm") ? "aarch64-linux" : "x86_64-linux";
    }
}
