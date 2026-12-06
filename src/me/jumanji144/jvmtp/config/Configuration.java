package me.jumanji144.jvmtp.config;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.regex.Pattern;
import me.jumanji144.jvmtp.config.NamingScheme;
import me.jumanji144.jvmtp.config.ObfuscationFilter;
import me.jumanji144.jvmtp.config.OptimizationLevel;
import me.jumanji144.jvmtp.util.Platform;

public final class Configuration {
    private final Map<String, String> properties;

    private Configuration(Map<String, String> properties) {
        this.properties = properties;
    }

    public static Configuration empty() {
        return new Configuration(new LinkedHashMap<>());
    }

    public static Configuration load(File source) throws IOException {
        Properties loaded = new Properties();
        try (Reader reader = Files.newBufferedReader(source.toPath(), StandardCharsets.UTF_8)) {
            loaded.load(reader);
        }
        Map<String, String> values = new LinkedHashMap<>();
        for (String name : loaded.stringPropertyNames()) {
            values.put(name, loaded.getProperty(name));
        }
        return new Configuration(values);
    }

    public static Configuration fromMap(Map<String, String> values) {
        return new Configuration(new LinkedHashMap<>(values));
    }

    public Builder toBuilder() {
        return new Builder(new LinkedHashMap<>(properties));
    }

    public static Builder builder() {
        return new Builder(new LinkedHashMap<>());
    }

    public Map<String, String> asMap() {
        return Collections.unmodifiableMap(properties);
    }

    public boolean has(String key) {
        return properties.containsKey(key);
    }

    public String getString(String key) {
        return properties.get(key);
    }

    public String getString(String key, String defaultValue) {
        String value = properties.get(key);
        return value != null ? value : defaultValue;
    }

    public String getStringAny(String key, String ... defaultValue) {
        String value = properties.get(key);
        if (value != null) {
            return value;
        }
        for (String candidate : defaultValue) {
            if (candidate != null) {
                return candidate;
            }
        }
        return null;
    }

    public boolean getBool(String key, boolean defaultValue) {
        String value = properties.get(key);
        return value == null ? defaultValue : Boolean.parseBoolean(value.trim());
    }

    public int getInt(String key, int defaultValue) {
        String value = properties.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    public List<String> getList(String key) {
        List<String> result = new ArrayList<>();
        String value = properties.get(key);
        if (value != null) {
            for (String part : value.split(",")) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    result.add(trimmed);
                }
            }
        }
        String prefix = key + ".";
        TreeMap<Integer, String> indexed = new TreeMap<>();
        for (Map.Entry<String, String> entry : properties.entrySet()) {
            String propertyKey = entry.getKey();
            if (propertyKey.startsWith(prefix)) {
                String suffix = propertyKey.substring(prefix.length());
                if (lambda$getList$0(suffix)) {
                    indexed.put(Integer.parseInt(suffix), entry.getValue());
                }
            }
        }
        for (String item : indexed.values()) {
            if (!result.contains(item)) {
                result.add(item);
            }
        }
        return result;
    }

    public Path getPath(String key) {
        String value = properties.get(key);
        return value == null ? null : Paths.get(value);
    }

    public Path getPath(String key, String defaultValue) {
        String value = properties.get(key);
        return Paths.get(value != null ? value : defaultValue);
    }

    public Path compilerPath() {
        return getPath(Keys.COMPILER_PATH, "zig");
    }

    public Path buildFolder() {
        return getPath(Keys.COMPILER_BUILD, "jvmtp");
    }

    public String compilerVersion() {
        return getString(Keys.COMPILER_VERSION, "");
    }

    public List<Platform> targetPlatforms() {
        List<Platform> result = new ArrayList<>();
        for (String pattern : getList(Keys.TARGET_PLATFORMS)) {
            if (!lambda$targetPlatforms$1(pattern)) {
                continue;
            }
            try {
                result.add(Platform.fromString(pattern));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return result;
    }

    public String nativeAnnotation() {
        return getString(Keys.NATIVE_ANNOTATION, "Native");
    }

    public String direction() {
        return getString(Keys.NATIVE_DIRECTION, "include");
    }

    public boolean stripNativeAnnotation() {
        return getBool(Keys.NATIVE_STRIP, false);
    }

    public boolean extractInit() {
        return getBool(Keys.EXTRACT_INIT, true);
    }

    public boolean extractClinit() {
        return getBool(Keys.EXTRACT_CLINIT, true);
    }

    public boolean stripDebugInfo() {
        return getBool(Keys.DEBUG_STRIP, false);
    }

    public boolean generateMapFile() {
        return getBool(Keys.DEBUG_MAP, false);
    }

    public boolean debugTrace() {
        return getBool(Keys.DEBUG_TRACE, false);
    }

    public List<String> includePatterns() {
        return getList(Keys.FILTER_INCLUDE);
    }

    public List<String> excludePatterns() {
        return getList(Keys.FILTER_EXCLUDE);
    }

    public OptimizationLevel optimizationLevel() {
        return OptimizationLevel.parse(getString(Keys.COMPILER_OPTIMIZATION, "2"));
    }

    public boolean aggressiveInline() {
        return getBool(Keys.COMPILER_AGGRESSIVE_INLINE, false);
    }

    public boolean lto() {
        return getBool(Keys.COMPILER_LTO, false);
    }

    public boolean branchHints() {
        return getBool(Keys.COMPILER_BRANCH_HINTS, true);
    }

    public boolean obfuscationEnabled() {
        return getBool(Keys.OBFUSCATION_ENABLE, false);
    }

    public boolean obfuscateConstants() {
        return getBool(Keys.OBFUSCATION_CONSTANTS, false);
    }

    public boolean obfuscateConstantsMba() {
        return getBool(Keys.OBFUSCATION_CONSTANTS_MBA, false);
    }

    public boolean obfuscateArithmetic() {
        return getBool(Keys.OBFUSCATION_ARITHMETIC, false);
    }

    public boolean obfuscatePredicates() {
        return getBool(Keys.OBFUSCATION_PREDICATES, false);
    }

    public boolean obfuscatePredicatesIndirect() {
        return getBool(Keys.OBFUSCATION_PREDICATES_INDIRECT, false);
    }

    public boolean obfuscateStrings() {
        return getBool(Keys.OBFUSCATION_STRINGS, false);
    }

    public boolean obfuscateCalls() {
        return getBool(Keys.OBFUSCATION_CALLS, false);
    }

    public boolean obfuscateCallsInline() {
        return getBool(Keys.OBFUSCATION_CALLS_INLINE, false);
    }

    public boolean obfuscateCallsNative() {
        return getBool(Keys.OBFUSCATION_CALLS_NATIVE, false);
    }

    public boolean obfuscateCallsMerge() {
        return getBool(Keys.OBFUSCATION_CALLS_MERGE, false);
    }

    public boolean obfuscateFlatten() {
        return getBool(Keys.OBFUSCATION_FLATTEN, false);
    }

    public boolean obfuscateJumps() {
        return getBool(Keys.OBFUSCATION_JUMPS, false);
    }

    public boolean safeEnv() {
        return getBool(Keys.COMPILER_SAFE_ENV, false);
    }

    public boolean safeEnvAggressive() {
        return getBool(Keys.COMPILER_SAFE_ENV_AGGRESSIVE, false);
    }

    public boolean antiDebugEnabled() {
        return getBool(Keys.ANTIDEBUG_ENABLE, false);
    }

    public boolean antiDebugNative() {
        return getBool(Keys.ANTIDEBUG_NATIVE, true);
    }

    public boolean antiDebugAgent() {
        return getBool(Keys.ANTIDEBUG_AGENT, true);
    }

    public ObfuscationFilter obfuscationFilter(String pattern) {
        List<String> include = new ArrayList<>(includePatterns());
        include.add(pattern);
        return ObfuscationFilter.of(include, excludePatterns());
    }

    public boolean exportAllSymbols() {
        return getBool(Keys.COMPILER_EXPORT_ALL_SYMBOLS, false);
    }

    public boolean intrinsics() {
        return getBool(Keys.INTRINSICS_ENABLE, false);
    }

    public boolean hotspotFieldIntrinsic() {
        return getBool(Keys.INTRINSICS_HOTSPOT_FIELD, false);
    }

    public boolean hotspotArrayIntrinsic() {
        return getBool(Keys.INTRINSICS_HOTSPOT_ARRAY, false);
    }

    public boolean hotspotRefsIntrinsic() {
        return getBool(Keys.INTRINSICS_HOTSPOT_REFS, false);
    }

    public boolean hotspotCastIntrinsic() {
        return getBool(Keys.INTRINSICS_HOTSPOT_CAST, false);
    }

    public boolean hotspotOnly() {
        return getBool(Keys.INTRINSICS_HOTSPOT_ONLY, false);
    }

    public boolean rustEnabled() {
        if (!getBool(Keys.RUST_ENABLE, false)) {
            return false;
        }
        return lambda$rustEnabled$2(rustPath());
    }

    public String rustVersion() {
        return getString(Keys.RUST_VERSION, "1.93.1");
    }

    public Path rustPath() {
        return getPath(Keys.RUST_PATH, "jvmtp-rust");
    }

    public boolean licenseEnabled() {
        return getBool(Keys.LICENSE_ENABLE, false);
    }

    public Path licenseFile() {
        return getPath(Keys.LICENSE_FILE);
    }

    public String watermark() {
        return getString(Keys.LICENSE_WATERMARK, "");
    }

    public boolean trialMode() {
        return getBool(Keys.LICENSE_TRIAL, false);
    }

    public boolean compressResources() {
        return getBool(Keys.RESOURCES_COMPRESS, true);
    }

    public boolean packerEnabled() {
        return getBool(Keys.PACKER_ENABLE, false);
    }

    public Path androidNdk() {
        return getPath(Keys.ANDROID_NDK);
    }

    public int androidApiLevel() {
        return getInt(Keys.ANDROID_API, 21);
    }

    public boolean vmpSupportEnabled() {
        return getBool(Keys.VMP_SUPPORT, false);
    }

    public List<String> platformCompilerOptions(String platformKey) {
        if (!lambda$platformCompilerOptions$3(platformKey)) {
            return List.of();
        }
        return getList(Keys.COMPILER_OPTIONS_PREFIX + "." + platformKey);
    }

    public NamingScheme.Parsed renameClinitScheme() {
        return NamingScheme.parse(getString(Keys.RENAME_CLINIT, "$clinit$"));
    }

    public NamingScheme.Parsed renameInitScheme() {
        return NamingScheme.parse(getString(Keys.RENAME_INIT, "$init$"));
    }

    public NamingScheme.Parsed loaderPackageScheme() {
        return NamingScheme.parse(getString(Keys.RENAME_LOADER_PACKAGE, "me/jumanji144/jvmtp/runtime"));
    }

    public NamingScheme.Parsed loaderClassScheme() {
        return NamingScheme.parse(getString(Keys.RENAME_LOADER_CLASS, "NativeLoader"));
    }

    public boolean acceptsClass(String className) {
        List<String> include = includePatterns();
        List<String> exclude = excludePatterns();
        boolean included = include.isEmpty();
        for (String pattern : include) {
            if (lambda$acceptsClass$5(className, pattern)) {
                included = true;
                break;
            }
        }
        for (String pattern : exclude) {
            if (lambda$acceptsClass$4(className, pattern)) {
                return false;
            }
        }
        return included;
    }

    static boolean matchesPattern(String candidate, String pattern) {
        if (candidate == null || pattern == null) {
            return false;
        }
        StringBuilder regex = new StringBuilder();
        for (int index = 0; index < pattern.length(); ) {
            char current = pattern.charAt(index++);
            if (current == '*') {
                if (index < pattern.length() && pattern.charAt(index) == '*') {
                    index++;
                    regex.append(".*");
                } else {
                    regex.append("[^/.]*");
                }
            } else if (current == '?') {
                regex.append("[^/.]");
            } else {
                regex.append(Pattern.quote(String.valueOf(current)));
            }
        }
        return Pattern.matches(regex.toString(), candidate);
    }

    private static boolean lambda$acceptsClass$5(String className, String pattern) {
        return matchesPattern(className, pattern);
    }

    private static boolean lambda$acceptsClass$4(String className, String pattern) {
        return matchesPattern(className, pattern);
    }

    private static boolean lambda$platformCompilerOptions$3(String platformKey) {
        for (Platform platform : Platform.values()) {
            if (platform.getName().equals(platformKey)) {
                return true;
            }
        }
        return false;
    }

    private static boolean lambda$rustEnabled$2(Path toolchainPath) {
        return toolchainPath != null && Files.isDirectory(toolchainPath)
                && Files.exists(toolchainPath.resolve("bin").resolve("cargo"));
    }

    private static boolean lambda$targetPlatforms$1(String pattern) {
        return pattern != null && !pattern.trim().isEmpty();
    }

    private static boolean lambda$getList$0(String key) {
        if (key == null || key.isEmpty()) {
            return false;
        }
        for (int index = 0; index < key.length(); index++) {
            if (key.charAt(index) < '0' || key.charAt(index) > '9') {
                return false;
            }
        }
        return true;
    }

    public static final class Builder {
        private final Map<String, String> values;

        private Builder(Map<String, String> initialEntries) {
            this.values = initialEntries;
        }

        public Builder set(String key, String stringValue) {
            values.put(key, stringValue);
            return this;
        }

        public Builder set(String key, boolean booleanValue) {
            values.put(key, Boolean.toString(booleanValue));
            return this;
        }

        public Builder set(String key, int intValue) {
            values.put(key, Integer.toString(intValue));
            return this;
        }

        public Builder setAll(Map<String, String> entries) {
            values.putAll(entries);
            return this;
        }

        public Configuration build() {
            return new Configuration(new LinkedHashMap<>(values));
        }
    }

    public static final class Keys {
        public static final String COMPILER_PATH = "compiler.path";
        public static final String COMPILER_VERSION = "compiler.version";
        public static final String COMPILER_BUILD = "compiler.build";
        public static final String COMPILER_OPTIMIZATION = "compiler.optimization";
        public static final String COMPILER_AGGRESSIVE_INLINE = "compiler.aggressive-inline";
        public static final String COMPILER_LTO = "compiler.lto";
        public static final String COMPILER_BRANCH_HINTS = "compiler.branch-hints";
        public static final String OBFUSCATION_ENABLE = "obfuscation.enable";
        public static final String OBFUSCATION_CONSTANTS = "obfuscation.constants";
        public static final String OBFUSCATION_CONSTANTS_MBA = "obfuscation.constants.mba";
        public static final String OBFUSCATION_ARITHMETIC = "obfuscation.arithmetic";
        public static final String OBFUSCATION_PREDICATES = "obfuscation.predicates";
        public static final String OBFUSCATION_PREDICATES_INDIRECT = "obfuscation.predicates.indirect";
        public static final String OBFUSCATION_STRINGS = "obfuscation.strings";
        public static final String OBFUSCATION_CALLS = "obfuscation.calls";
        public static final String OBFUSCATION_CALLS_INLINE = "obfuscation.calls.inline";
        public static final String OBFUSCATION_CALLS_NATIVE = "obfuscation.calls.native";
        public static final String OBFUSCATION_CALLS_MERGE = "obfuscation.calls.merge";
        public static final String OBFUSCATION_FLATTEN = "obfuscation.flatten";
        public static final String OBFUSCATION_JUMPS = "obfuscation.jumps";
        public static final String OBFUSCATION_INCLUDE_SUFFIX = ".include";
        public static final String OBFUSCATION_EXCLUDE_SUFFIX = ".exclude";
        public static final String OBFUSCATION_INCLUDE = "obfuscation.include";
        public static final String OBFUSCATION_EXCLUDE = "obfuscation.exclude";
        public static final String COMPILER_SAFE_ENV = "compiler.safe-env";
        public static final String COMPILER_SAFE_ENV_AGGRESSIVE = "compiler.safe-env.aggressive";
        public static final String ANTIDEBUG_ENABLE = "antidebug.enable";
        public static final String ANTIDEBUG_NATIVE = "antidebug.native";
        public static final String ANTIDEBUG_AGENT = "antidebug.agent";
        public static final String COMPILER_EXPORT_ALL_SYMBOLS = "compiler.export-all-symbols";
        public static final String COMPILER_OPTIONS_PREFIX = "compiler.options";
        public static final String COMPILER_INTRINSICS = "compiler.intrinsics";
        public static final String NATIVE_ANNOTATION = "native.annotation";
        public static final String NATIVE_DIRECTION = "native.direction";
        public static final String NATIVE_STRIP = "native.strip";
        public static final String EXTRACT_INIT = "extract.init";
        public static final String EXTRACT_CLINIT = "extract.clinit";
        public static final String DEBUG_STRIP = "debug.strip";
        public static final String DEBUG_MAP = "debug.map";
        public static final String DEBUG_TRACE = "debug.trace";
        public static final String FILTER_INCLUDE = "filter.include";
        public static final String FILTER_EXCLUDE = "filter.exclude";
        public static final String TARGET_PLATFORMS = "target.platforms";
        public static final String RENAME_CLINIT = "rename.clinit";
        public static final String RENAME_INIT = "rename.init";
        public static final String RENAME_LOADER_PACKAGE = "rename.loader-package";
        public static final String RENAME_LOADER_CLASS = "rename.loader-class";
        public static final String INTRINSICS_ENABLE = "intrinsics.enable";
        public static final String INTRINSICS_HOTSPOT_FIELD = "intrinsics.hotspot.field";
        public static final String INTRINSICS_HOTSPOT_ARRAY = "intrinsics.hotspot.array";
        public static final String INTRINSICS_HOTSPOT_REFS = "intrinsics.hotspot.refs";
        public static final String INTRINSICS_HOTSPOT_CAST = "intrinsics.hotspot.cast";
        public static final String INTRINSICS_HOTSPOT_ONLY = "intrinsics.hotspot.only";
        public static final String RUST_ENABLE = "rust.enable";
        public static final String RUST_VERSION = "rust.version";
        public static final String RUST_PATH = "rust.path";
        public static final String LICENSE_ENABLE = "license.enable";
        public static final String LICENSE_FILE = "license.file";
        public static final String LICENSE_WATERMARK = "license.watermark";
        public static final String LICENSE_TRIAL = "license.trial";
        public static final String RESOURCES_COMPRESS = "resources.compress";
        public static final String PACKER_ENABLE = "packer.enable";
        public static final String ANDROID_NDK = "android.ndk";
        public static final String ANDROID_API = "android.api";
        public static final String VMP_SUPPORT = "compiler.vmp-support";

        private Keys() {
        }
    }
}
