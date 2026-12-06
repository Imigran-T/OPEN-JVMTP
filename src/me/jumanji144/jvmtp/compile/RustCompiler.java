package me.jumanji144.jvmtp.compile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import me.jumanji144.jvmtp.util.Platform;

public class RustCompiler {
    private static final String DIST = "https://static.rust-lang.org/dist/";
    private Path sysroot;
    private Path cargoHome;

    public Path downloadToolchain(Path toolchainDir, String version, Platform platform, List<Platform> items) throws IOException {
        this.sysroot = toolchainDir;
        this.cargoHome = toolchainDir;
        Files.createDirectories(toolchainDir);
        String host = rustTriple(platform);
        downloadComponent("rustc", version, host);
        downloadComponent("cargo", version, host);
        downloadComponent("rust-std", version, host);
        if (items != null) {
            for (Platform item : items) {
                if (item == null) {
                    continue;
                }
                String triple = rustTriple(item);
                if (!triple.equals(host)) {
                    downloadComponent("rust-std", version, triple);
                }
            }
        }
        return sysroot;
    }

    public Path cargoBuildStaticlib(Path projectDir, Platform platform) throws CompilerException {
        ensureDownloaded();
        String triple = rustTriple(platform);
        List<String> command = new ArrayList<>();
        command.add(cargoExecutable().toString());
        command.add("build");
        command.add("--release");
        command.add("--lib");
        command.add("--manifest-path");
        command.add(projectDir.resolve("Cargo.toml").toString());
        command.add("--target");
        command.add(triple);
        runCargo(command, projectDir);
        Path targetDir = projectDir.resolve("target").resolve(triple).resolve("release");
        try (Stream<Path> paths = Files.walk(targetDir)) {
            for (Path candidate : paths.filter(RustCompiler::lambda$cargoBuildStaticlib$0).toList()) {
                return candidate;
            }
        } catch (IOException e) {
            throw new CompilerException(projectDir, "cannot inspect " + targetDir, e);
        }
        throw lambda$cargoBuildStaticlib$1(projectDir, targetDir);
    }

    public static String rustTriple(Platform platform) {
        if (platform == null) {
            throw new IllegalArgumentException("platform is null");
        }
        return switch (platform) {
            case WINDOWS_X64 -> "x86_64-pc-windows-msvc";
            case WINDOWS_AARCH64 -> "aarch64-pc-windows-msvc";
            case LINUX_X64 -> "x86_64-unknown-linux-gnu";
            case LINUX_AARCH64 -> "aarch64-unknown-linux-gnu";
            case MACOS_X64 -> "x86_64-apple-darwin";
            case MACOS_AARCH64 -> "aarch64-apple-darwin";
            case ANDROID_X64 -> "x86_64-linux-android";
            case ANDROID_X86 -> "i686-linux-android";
            case ANDROID_AARCH64 -> "aarch64-linux-android";
            case ANDROID_ARM -> "armv7-linux-androideabi";
        };
    }

    private void downloadComponent(String component, String version, String host) throws IOException {
        if (sysroot == null) {
            ensureDownloaded();
        }
        String fileName = component + "-" + version + "-" + host + ".tar.xz";
        URI uri = URI.create(DIST + version + "/" + fileName);
        Path archive = Files.createTempFile("jvmtp-rust-component-", ".tar.xz");
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder(uri).GET().build();
        try {
            HttpResponse<Path> response = client.send(request, HttpResponse.BodyHandlers.ofFile(archive));
            int status = response.statusCode();
            if (status < 200 || status >= 300) {
                throw new IOException("download " + uri + " returned " + status);
            }
            Path extractDir = Files.createTempDirectory("jvmtp-rust-extract-");
            try {
                extractTarXz(archive, extractDir);
                Path root = extractDir;
                try (Stream<Path> children = Files.list(extractDir)) {
                    List<Path> entries = children.toList();
                    if (entries.size() == 1 && Files.isDirectory(entries.get(0))) {
                        root = entries.get(0);
                    }
                }
                mergeTree(root, sysroot);
            } finally {
                deleteRecursively(extractDir);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("download interrupted for " + uri, e);
        } finally {
            Files.deleteIfExists(archive);
        }
    }

    private static void mergeTree(Path sourcePath, Path targetPath) throws IOException {
        if (Files.isDirectory(sourcePath)) {
            Files.createDirectories(targetPath);
            try (Stream<Path> paths = Files.walk(sourcePath)) {
                for (Path source : paths.toList()) {
                    Path target = targetPath.resolve(sourcePath.relativize(source).toString());
                    if (Files.isDirectory(source)) {
                        Files.createDirectories(target);
                    } else {
                        Path parent = target.getParent();
                        if (parent != null) {
                            Files.createDirectories(parent);
                        }
                        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
                    }
                }
            }
        } else {
            Path parent = targetPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.COPY_ATTRIBUTES);
        }
    }

    private static void extractTarXz(Path archivePath, Path targetDir) throws IOException {
        Files.createDirectories(targetDir);
        ProcessBuilder builder = new ProcessBuilder("tar", "-xJf", archivePath.toAbsolutePath().toString(), "-C", targetDir.toAbsolutePath().toString());
        builder.redirectErrorStream(true);
        Process process = builder.start();
        try (InputStream stream = process.getInputStream()) {
            stream.transferTo(OutputStream.nullOutputStream());
        }
        int exit;
        try {
            exit = process.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("tar extraction interrupted for " + archivePath, e);
        }
        if (exit != 0) {
            throw new IOException("tar extraction of " + archivePath + " exited with " + exit);
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (path == null || !Files.exists(path)) {
            return;
        }
        if (Files.isDirectory(path)) {
            try (Stream<Path> paths = Files.walk(path)) {
                for (Path entry : paths.sorted(Comparator.reverseOrder()).toList()) {
                    lambda$deleteRecursively$2(entry);
                }
            }
        } else {
            lambda$deleteRecursively$2(path);
        }
    }

    private void runCargo(List<String> items, Path workingDir) throws CompilerException {
        ProcessBuilder builder = new ProcessBuilder(items);
        builder.directory(workingDir.toFile());
        builder.redirectErrorStream(true);
        String arguments = String.join(" ", items);
        try {
            Process process = builder.start();
            StringBuilder output = new StringBuilder();
            try (InputStream stream = process.getInputStream()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = stream.read(buffer)) != -1) {
                    output.append(new String(buffer, 0, read, StandardCharsets.UTF_8));
                }
            }
            int exit = process.waitFor();
            if (exit != 0) {
                throw new CompilerException(workingDir, arguments, new IOException(output.toString()));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new CompilerException(workingDir, arguments, e);
        } catch (IOException e) {
            throw new CompilerException(workingDir, arguments, e);
        }
    }

    private Path cargoExecutable() {
        return binExecutable("cargo");
    }

    private Path rustcExecutable() {
        return binExecutable("rustc");
    }

    private Path binExecutable(String component) {
        ensureDownloaded();
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        String extension = os.contains("windows") ? ".exe" : "";
        Path binary = cargoHome.resolve("bin").resolve(component + extension);
        if (!Files.isRegularFile(binary)) {
            throw new CompilerException(cargoHome, "missing rust executable " + component, null);
        }
        return binary;
    }

    private void ensureDownloaded() {
        if (sysroot != null && Files.isDirectory(sysroot)) {
            return;
        }
        Path base = Paths.get(System.getProperty("user.home"), ".jvmtp", "rust");
        sysroot = base.resolve("toolchain");
        cargoHome = base.resolve("cargo");
        try {
            Platform current = Platform.current();
            downloadToolchain(sysroot, "stable", current, List.of(current));
        } catch (IOException e) {
            throw new CompilerException(sysroot, "rust toolchain download failed", e);
        }
    }

    private static void lambda$deleteRecursively$2(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static CompilerException lambda$cargoBuildStaticlib$1(Path sourcePath, Path targetPath) {
        return new CompilerException(sourcePath, "no static library produced in " + targetPath, null);
    }

    private static boolean lambda$cargoBuildStaticlib$0(Path path) {
        String name = path.getFileName().toString();
        return name.startsWith("lib") && name.endsWith(".a");
    }
}
