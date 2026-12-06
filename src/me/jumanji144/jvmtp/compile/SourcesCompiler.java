package me.jumanji144.jvmtp.compile;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import me.jumanji144.jvmtp.compile.CompilerException;
import me.jumanji144.jvmtp.compile.RustCompiler;
import me.jumanji144.jvmtp.compile.SourceCompiler;
import me.jumanji144.jvmtp.config.Configuration;
import me.jumanji144.jvmtp.util.Platform;

public class SourcesCompiler {
    private static final String RUST_CRATE_NAME = "user_intrinsics";
    private static final String RUST_HEADER = "rust_intrinsics.h";
    private final Path buildFolder;
    private final SourceCompiler sourceCompiler;
    private final List<Platform> targetPlatforms;
    private final RustCompiler rustCompiler;

    public SourcesCompiler(Path buildFolder, SourceCompiler sourceCompiler, List<Platform> targetPlatforms) {
        this(buildFolder, sourceCompiler, targetPlatforms, null);
    }

    public SourcesCompiler(Path buildFolder, SourceCompiler sourceCompiler, List<Platform> targetPlatforms, RustCompiler rustCompiler) {
        this.buildFolder = buildFolder;
        this.sourceCompiler = sourceCompiler;
        this.targetPlatforms = targetPlatforms;
        this.rustCompiler = rustCompiler;
    }

    public void createBuildFolder() throws IOException {
        if (Files.exists(buildFolder)) {
            try (Stream<Path> paths = Files.walk(buildFolder)) {
                List<Path> stale = paths.filter(SourcesCompiler::lambda$createBuildFolder$0)
                        .sorted(Comparator.reverseOrder())
                        .collect(Collectors.toList());
                for (Path path : stale) {
                    lambda$createBuildFolder$1(path);
                }
            }
        }
        Files.createDirectories(buildFolder);
        Files.createDirectories(buildFolder.resolve("src"));
        Files.createDirectories(buildFolder.resolve("obj"));
        Files.createDirectories(buildFolder.resolve("lib"));
        Files.createDirectories(buildFolder.resolve("rust"));
    }

    public void initializeCompiler() {
        sourceCompiler.addIncludePath(buildFolder);
        sourceCompiler.addIncludePath(buildFolder.resolve("src"));
        sourceCompiler.setStripSymbols(false);
        sourceCompiler.setGenerateMapFile(true);
        sourceCompiler.setExportAllSymbols(false);
        sourceCompiler.setAggressiveInline(true);
    }

    public void copyInternalFiles() throws IOException {
        Path internal = buildFolder.resolve("src").resolve("internal");
        Files.createDirectories(internal);
        List<String> resources = List.of("jvmtp_runtime.h", RUST_HEADER, "intrinsics.cpp", "crate_manifest.toml");
        for (String name : resources) {
            String location = "me/jumanji144/jvmtp/internal/" + name;
            URL resource = SourcesCompiler.class.getClassLoader().getResource(location);
            if (resource != null) {
                copyInternalFromClasspath(internal.resolve(name), internal.resolve(name), resource);
            } else {
                copyInternalFromBlob(internal.resolve(name), internal.resolve(name), location);
            }
        }
        StringBuilder manifest = new StringBuilder();
        try (Stream<Path> paths = Files.walk(internal)) {
            for (Path path : paths.filter(SourcesCompiler::lambda$copyInternalFiles$2).collect(Collectors.toList())) {
                lambda$copyInternalFiles$3(manifest, path);
            }
        }
        Files.writeString(internal.resolve("manifest.txt"), manifest.toString(), StandardCharsets.UTF_8);
    }

    private void obfuscateIntrinsics(Path inputDir, Path outputDir, List<Path> items) throws IOException {
        Files.createDirectories(outputDir);
        for (Path item : items) {
            Path relative = inputDir.relativize(item);
            Path target = outputDir.resolve(relative.toString());
            Files.createDirectories(target.getParent());
            Files.copy(item, target, StandardCopyOption.REPLACE_EXISTING);
            rewriteObfuscated(target, true);
            rewriteCallsOnly(target);
        }
    }

    private void obfuscateHeader(Path headerPath, Map<String, String> config) throws IOException {
        String text = Files.readString(headerPath, StandardCharsets.UTF_8);
        text = rewriteIncludes(text, config);
        String guard = obfHeaderName(headerPath.getFileName().toString()).toUpperCase(Locale.ROOT);
        text = "#ifndef " + guard + "\n#define " + guard + "\n" + text + "\n#endif\n";
        Files.writeString(headerPath, text, StandardCharsets.UTF_8);
    }

    static String obfHeaderName(String headerName) {
        int hash = 0x811C9DC5;
        for (int i = 0; i < headerName.length(); i++) {
            hash = (hash ^ headerName.charAt(i)) * 16777619;
        }
        return "jvmtp_h_" + Integer.toHexString(hash);
    }

    private void applyIncludeRedirects(Path sourcePath, Path outputPath, Map<String, String> redirects) throws IOException {
        Files.createDirectories(outputPath);
        try (Stream<Path> paths = Files.walk(sourcePath)) {
            List<Path> selected = paths.filter(SourcesCompiler::lambda$applyIncludeRedirects$4)
                    .collect(Collectors.toList());
            for (Path path : selected) {
                String text = Files.readString(path, StandardCharsets.UTF_8);
                Path target = outputPath.resolve(sourcePath.relativize(path).toString());
                Files.createDirectories(target.getParent());
                Files.writeString(target, rewriteIncludes(text, redirects), StandardCharsets.UTF_8);
            }
        }
    }

    static String rewriteIncludes(String source, Map<String, String> redirects) {
        StringBuilder result = new StringBuilder(source.length());
        int index = 0;
        while (index < source.length()) {
            int lineEnd = source.indexOf('\n', index);
            if (lineEnd < 0) {
                lineEnd = source.length();
            }
            String line = source.substring(index, lineEnd);
            int directive = line.indexOf("#include");
            if (directive >= 0) {
                int open = line.indexOf('"', directive);
                int close = open < 0 ? -1 : line.indexOf('"', open + 1);
                if (close > open) {
                    String key = line.substring(open + 1, close);
                    String replacement = redirects.get(key);
                    if (replacement != null) {
                        line = line.substring(0, open + 1) + replacement + line.substring(close);
                    }
                }
            }
            result.append(line);
            if (lineEnd < source.length()) {
                result.append('\n');
            }
            index = lineEnd + 1;
        }
        return result.toString();
    }

    private void rewriteCallsOnly(Path sourcePath) throws IOException {
        String text = Files.readString(sourcePath, StandardCharsets.UTF_8);
        String rewritten = text.replace("jvmtp_call_", "");
        if (!rewritten.equals(text)) {
            Files.writeString(sourcePath, rewritten, StandardCharsets.UTF_8);
        }
    }

    private void rewriteObfuscated(Path sourcePath, boolean flag) throws IOException {
        if (!flag) {
            return;
        }
        String text = Files.readString(sourcePath, StandardCharsets.UTF_8);
        StringBuilder result = new StringBuilder(text.length());
        int index = 0;
        while (index < text.length()) {
            int lineEnd = text.indexOf('\n', index);
            if (lineEnd < 0) {
                lineEnd = text.length();
            }
            String line = text.substring(index, lineEnd);
            int directive = line.indexOf("#include");
            if (directive >= 0) {
                int open = line.indexOf('"', directive);
                int close = open < 0 ? -1 : line.indexOf('"', open + 1);
                if (close > open) {
                    String name = line.substring(open + 1, close);
                    line = line.substring(0, open + 1) + obfHeaderName(name) + ".h" + line.substring(close);
                }
            }
            result.append(line);
            if (lineEnd < text.length()) {
                result.append('\n');
            }
            index = lineEnd + 1;
        }
        Files.writeString(sourcePath, result.toString(), StandardCharsets.UTF_8);
    }

    private void copyInternalFromClasspath(Path sourcePath, Path targetPath, URL resourceUrl) throws IOException {
        Files.createDirectories(targetPath.getParent());
        try (InputStream input = resourceUrl.openStream()) {
            Files.copy(input, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void copyInternalFromBlob(Path sourcePath, Path targetPath, String resourceName) throws IOException {
        try (InputStream input = SourcesCompiler.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (input == null) {
                throw new IOException("missing resource " + resourceName + " for " + sourcePath);
            }
            Files.createDirectories(targetPath.getParent());
            Files.copy(input, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private List<Path> copyFiles(Path path2, Path path22, Path path32) throws IOException {
        List<Path> copied = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(path2)) {
            for (Path path : paths.filter(SourcesCompiler::lambda$copyFiles$5).collect(Collectors.toList())) {
                lambda$copyFiles$6(path, copied, path2, path32);
            }
        }
        return copied;
    }

    public Map<Platform, Path> compileSources(Map<String, String> sources) throws IOException, CompilerException {
        return compileSources(sources, Configuration.empty());
    }

    public Map<Platform, Path> compileSources(Map<String, String> sources, Configuration config) throws IOException, CompilerException {
        Map<Platform, Path> results = new LinkedHashMap<>();
        Path sourceRoot = buildFolder.resolve("src");
        Files.createDirectories(sourceRoot);
        for (Map.Entry<String, String> entry : sources.entrySet()) {
            Path file = sourceRoot.resolve(entry.getKey());
            Files.createDirectories(file.getParent());
            Files.writeString(file, entry.getValue(), StandardCharsets.UTF_8);
        }
        List<Path> cSources = new ArrayList<>();
        List<Path> cppSources = new ArrayList<>();
        List<Path> headers = new ArrayList<>();
        List<Path> rustSources = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(sourceRoot)) {
            for (Path path : paths.collect(Collectors.toList())) {
                if (lambda$compileSources$7(path)) {
                    cSources.add(path);
                } else if (lambda$compileSources$8(path)) {
                    cppSources.add(path);
                } else if (lambda$compileSources$9(path)) {
                    headers.add(path);
                } else if (lambda$compileSources$10(path)) {
                    rustSources.add(path);
                }
            }
        }
        Map<String, String> redirects = new LinkedHashMap<>(config.asMap());
        applyIncludeRedirects(sourceRoot, buildFolder.resolve("prepared"), redirects);
        List<Path> objectsToBuild = new ArrayList<>(cSources);
        objectsToBuild.addAll(cppSources);
        for (Platform platform : targetPlatforms) {
            Path objectDir = buildFolder.resolve("obj").resolve(platform.name());
            Files.createDirectories(objectDir);
            List<Path> objects = new ArrayList<>();
            for (Path source : objectsToBuild) {
                Path object = objectDir.resolve(source.getFileName().toString() + ".o");
                sourceCompiler.compile(source, object, platform);
                objects.add(object);
            }
            Path output = buildFolder.resolve("lib").resolve("jvmtp_" + platform.name() + "." + platform.libraryExtension());
            sourceCompiler.link(objects, output, platform);
            results.put(platform, output);
        }
        if (!rustSources.isEmpty() && rustCompiler != null) {
            results.putAll(buildRustIntrinsics());
        }
        return results;
    }

    private Map<Platform, Path> buildRustIntrinsics() throws IOException, CompilerException {
        Map<Platform, Path> results = new LinkedHashMap<>();
        if (rustCompiler == null) {
            return results;
        }
        Path project = buildFolder.resolve("rust").resolve("source");
        Path crate = prepareUserCrate(project);
        Path synthesized = synthesizeCrate(List.of(crate));
        injectRustHeader(synthesized.resolve(RUST_HEADER));
        for (Platform platform : targetPlatforms) {
            Path library = rustCompiler.cargoBuildStaticlib(synthesized, platform);
            results.put(platform, library);
        }
        return results;
    }

    private Path prepareUserCrate(Path sourcePath) throws IOException {
        Path crateDir = buildFolder.resolve("rust").resolve(RUST_CRATE_NAME);
        Files.createDirectories(crateDir);
        try (Stream<Path> paths = Files.walk(sourcePath)) {
            for (Path path : paths.filter(SourcesCompiler::lambda$buildRustIntrinsics$11).collect(Collectors.toList())) {
                Path target = crateDir.resolve(sourcePath.relativize(path).toString());
                Files.createDirectories(target.getParent());
                Files.copy(path, target, StandardCopyOption.REPLACE_EXISTING);
            }
        }
        return crateDir;
    }

    private Path synthesizeCrate(List<Path> items) throws IOException {
        Path crateDir = buildFolder.resolve("rust").resolve(RUST_CRATE_NAME);
        Files.createDirectories(crateDir);
        StringBuilder manifest = new StringBuilder();
        manifest.append("[package]\nname = \"").append(RUST_CRATE_NAME).append("\"\nversion = \"0.1.0\"\nedition = \"2021\"\n\n");
        manifest.append("[lib]\ncrate-type = [\"staticlib\"]\n\n[dependencies]\n");
        for (Path item : items) {
            try (Stream<Path> paths = Files.walk(item)) {
                for (Path path : paths.filter(SourcesCompiler::lambda$buildRustIntrinsics$12).collect(Collectors.toList())) {
                    String relative = crateDir.relativize(path).toString().replace('\\', '/');
                    manifest.append(path.getFileName().toString().replace(".rs", ""))
                            .append(" = { path = \"").append(relative).append("\" }\n");
                }
            }
        }
        Files.writeString(crateDir.resolve("Cargo.toml"), manifest.toString(), StandardCharsets.UTF_8);
        return crateDir;
    }

    private void injectRustHeader(Path headerPath) throws IOException {
        Path crateDir = headerPath.getParent();
        if (crateDir == null) {
            return;
        }
        String header = "include!(\"" + RUST_HEADER + "\");\n";
        try (Stream<Path> paths = Files.walk(crateDir)) {
            for (Path path : paths.filter(SourcesCompiler::lambda$applyIncludeRedirects$4).collect(Collectors.toList())) {
                String text = Files.readString(path, StandardCharsets.UTF_8);
                if (!text.contains("include!")) {
                    Files.writeString(path, header + text, StandardCharsets.UTF_8);
                }
            }
        }
    }

    public void linkJars(Map<Platform, Path> jars) throws IOException {
        Path libDir = buildFolder.resolve("lib");
        Files.createDirectories(libDir);
        for (Map.Entry<Platform, Path> entry : jars.entrySet()) {
            Path source = entry.getValue();
            if (source == null || !Files.exists(source)) {
                continue;
            }
            Path target = libDir.resolve(entry.getKey().name() + "_" + source.getFileName().toString());
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static boolean lambda$buildRustIntrinsics$12(Path path) {
        return Files.isRegularFile(path) && path.getFileName().toString().endsWith(".rs");
    }

    private static boolean lambda$buildRustIntrinsics$11(Path path) {
        return Files.isDirectory(path) && Files.isRegularFile(path.resolve("Cargo.toml"));
    }

    private static boolean lambda$compileSources$10(Path path) {
        return Files.isRegularFile(path) && path.getFileName().toString().endsWith(".rs");
    }

    private static boolean lambda$compileSources$9(Path path) {
        return Files.isRegularFile(path) && path.getFileName().toString().endsWith(".h");
    }

    private static boolean lambda$compileSources$8(Path path) {
        return Files.isRegularFile(path) && path.getFileName().toString().endsWith(".cpp");
    }

    private static boolean lambda$compileSources$7(Path path) {
        return Files.isRegularFile(path) && path.getFileName().toString().endsWith(".c");
    }

    private static void lambda$copyFiles$6(Path path2, List items, Path path3, Path path4) {
        Path relative = path3.relativize(path2);
        Path destination = path4.resolve(relative.toString());
        try {
            Files.createDirectories(destination.getParent());
            Files.copy(path2, destination, StandardCopyOption.REPLACE_EXISTING);
            items.add(destination);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean lambda$copyFiles$5(Path path) {
        return Files.isRegularFile(path);
    }

    private static boolean lambda$applyIncludeRedirects$4(Path pattern) {
        String name = pattern.getFileName().toString();
        return name.endsWith(".h") || name.endsWith(".hpp");
    }

    private static void lambda$copyInternalFiles$3(StringBuilder output, Path sourcePath) {
        output.append(sourcePath.getFileName()).append('\n');
    }

    private static boolean lambda$copyInternalFiles$2(Path path) {
        return Files.isRegularFile(path);
    }

    private static void lambda$createBuildFolder$1(Path path) {
        path.toFile().delete();
    }

    private static boolean lambda$createBuildFolder$0(Path path) {
        return Files.isRegularFile(path);
    }
}
