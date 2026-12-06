package me.jumanji144.jvmtp.gui;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import me.jumanji144.jvmtp.gui.ConfigOption;
import me.jumanji144.jvmtp.gui.OptionType;
import me.jumanji144.jvmtp.util.Platform;

public final class ConfigSchema {
    private final List<Tab> tabs;

    


    private ConfigSchema(List<Tab> items) {
        this.tabs = items;
    }

    


    public List<Tab> tabs() {
        return this.tabs;
    }

    


    public List<Section> sections() {
        ArrayList<Section> items = new ArrayList<Section>();
        for (Tab tab : this.tabs) {
            items.addAll(tab.sections());
        }
        return items;
    }

    


    public List<ConfigOption> allOptions() {
        ArrayList<ConfigOption> items = new ArrayList<ConfigOption>();
        for (Tab tab : this.tabs) {
            for (Section section : tab.sections()) {
                items.addAll(section.options());
            }
        }
        return items;
    }

    


    private static String[] platformNames() {
        return (String[])Arrays.stream(Platform.values()).map(Platform::getName).toArray(String[]::new);
    }

    


    private static Section section(String sectionTitle, ConfigOption ... configOptionArray) {
        return new Section(sectionTitle, List.of(configOptionArray));
    }

    


    public static ConfigSchema build() {
        ArrayList<Tab> items = new ArrayList<Tab>();
        ArrayList<Section> items2 = new ArrayList<Section>();
        items2.add(ConfigSchema.section("Compiler", ConfigOption.of("compiler.path", "Compiler path", OptionType.PATH).defaultValue("zig").describe("Path to the zig compiler (or just \"zig\" if on PATH)."), ConfigOption.of("compiler.version", "Compiler version", OptionType.STRING).describe("Pinned zig version to auto-download when not found."), ConfigOption.of("compiler.build", "Build folder", OptionType.STRING).defaultValue("jvmtp").describe("Working directory for generated sources and native artifacts."), ConfigOption.of("compiler.optimization", "Optimization", OptionType.ENUM).choices("0", "1", "2", "3", "size").defaultValue("2").describe("Native optimization level (-O0..-O3, size=-Os)."), ConfigOption.of("compiler.aggressive-inline", "Aggressive inline", OptionType.BOOLEAN).defaultValue(false), ConfigOption.of("compiler.lto", "Link-time optimization", OptionType.BOOLEAN).defaultValue(false), ConfigOption.of("compiler.branch-hints", "Branch hints", OptionType.BOOLEAN).defaultValue(true), ConfigOption.of("compiler.export-all-symbols", "Export all symbols", OptionType.BOOLEAN).defaultValue(false).describe("Keep every native symbol exported (debugging aid)."), ConfigOption.of("compiler.safe-env", "Safe JNI env", OptionType.BOOLEAN).defaultValue(false).describe("Harden JNI environment access."), ConfigOption.of("compiler.safe-env.aggressive", "Safe env (aggressive)", OptionType.BOOLEAN).defaultValue(false).dependsOn("compiler.safe-env").describe("Verify every JNI table slot resolves into libjvm at load; terminates the process if one was redirected (also trips on legitimate agents).")));
        items2.add(ConfigSchema.section("Targets", ConfigOption.of("target.platforms", "Target platforms", OptionType.MULTI_ENUM).choices(ConfigSchema.platformNames()).trialRestricted().describe("Platforms to build native libraries for. Leave all unchecked to build only the host platform.")));
        ArrayList<ConfigOption> items3 = new ArrayList<ConfigOption>();
        for (Platform platform : Platform.values()) {
            items3.add(ConfigOption.of("compiler.options." + platform.getName(), platform.getName(), OptionType.STRING).describe("Extra space-separated compiler flags for " + platform.getName() + "."));
        }
        items2.add(new Section("Extra compiler flags (per platform)", items3));
        items.add(new Tab("Build", items2));
        ArrayList items4 = new ArrayList();
        items4.add(ConfigSchema.section("Method selection", ConfigOption.of("native.annotation", "Annotation name", OptionType.STRING).describe("Simple annotation name that marks methods for transpilation (e.g. Native)."), ConfigOption.of("native.direction", "Direction", OptionType.ENUM).choices("include", "exclude").defaultValue("include").describe("include: only annotated methods are transpiled. exclude: everything except annotated methods."), ConfigOption.of("native.strip", "Strip annotation", OptionType.BOOLEAN).defaultValue(false).describe("Remove the annotation from the output jar."), ConfigOption.of("extract.init", "Extract <init>", OptionType.BOOLEAN).defaultValue(true).experimental().describe("Extract constructor bodies so they can be transpiled. (CURRENTLY BROKEN FOR NON TRIVIAL CONSTRUCTORS (E.G. ZKM))"), ConfigOption.of("extract.clinit", "Extract <clinit>", OptionType.BOOLEAN).defaultValue(true).describe("Extract static-initializer bodies so they can be transpiled.")));
        items4.add(ConfigSchema.section("Class filter", ConfigOption.of("filter.include", "Class filter", OptionType.INCLUSION_EXCLUSION).pairedWith("filter.exclude").describe("Include/exclude class patterns (* = one segment, ** = many). Exclude wins over include.")));
        String sectionTitle = "Naming scheme: hash, alphabetic, random, or a fixed literal (e.g. fixed:myName).";
        items4.add(ConfigSchema.section("Naming", ConfigOption.of("rename.clinit", "<clinit> name", OptionType.ENUM).choices("hash", "alphabetic", "random").editable().defaultValue("$clinit$").describe(sectionTitle), ConfigOption.of("rename.init", "<init> name", OptionType.ENUM).choices("hash", "alphabetic", "random").editable().defaultValue("$init$").describe(sectionTitle), ConfigOption.of("rename.loader-package", "Loader package", OptionType.ENUM).choices("hash", "alphabetic", "random").editable().defaultValue("me/jumanji144/jvmtp/runtime").describe("Package of the injected native-loader class. " + sectionTitle), ConfigOption.of("rename.loader-class", "Loader class", OptionType.ENUM).choices("hash", "alphabetic", "random").editable().defaultValue("NativeLoader").describe("Name of the injected native-loader class. " + sectionTitle)));
        items4.add(ConfigSchema.section("Debug & resources", ConfigOption.of("debug.strip", "Strip debug info", OptionType.BOOLEAN).defaultValue(false), ConfigOption.of("debug.map", "Generate map file", OptionType.BOOLEAN).defaultValue(false), ConfigOption.of("debug.trace", "Debug trace", OptionType.BOOLEAN).defaultValue(false).describe("Emit verbose transpilation tracing."), ConfigOption.of("resources.compress", "Compress native resources", OptionType.BOOLEAN).defaultValue(true).describe("Pack native libraries into a single compressed blob streamed at runtime.")));
        items.add(new Tab("Transpilation", items4));
        ArrayList<Section> items5 = new ArrayList<Section>();
        items5.add(ConfigSchema.section("Obfuscation", ConfigOption.of("obfuscation.enable", "Enable obfuscation", OptionType.BOOLEAN).defaultValue(false).trialRestricted().describe("Master switch for all native obfuscation modules below."), ConfigOption.of("obfuscation.constants", "Opaque constants", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.enable").moduleFilter().describe("Encrypt int/long literals."), ConfigOption.of("obfuscation.constants.mba", "Constants via MBA", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.constants").moduleFilter().describe("Recover opaque constants through mixed boolean-arithmetic."), ConfigOption.of("obfuscation.arithmetic", "MBA arithmetic", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.enable").moduleFilter().describe("Rewrite integer add/sub/and/or/xor as mixed boolean-arithmetic."), ConfigOption.of("obfuscation.predicates", "Opaque predicates", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.enable").moduleFilter().describe("Add opaque branch guards."), ConfigOption.of("obfuscation.predicates.indirect", "Predicates (indirect)", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.predicates").moduleFilter().describe("Upgrade predicate guards to indirect-branch dispatch."), ConfigOption.of("obfuscation.strings", "String encryption", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.enable").moduleFilter().describe("Encrypt text literals."), ConfigOption.of("obfuscation.calls", "Call obfuscation", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.enable").moduleFilter().describe("Route JNI invocations through an unseal cipher."), ConfigOption.of("obfuscation.calls.inline", "Calls: inline cipher", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.calls").moduleFilter().describe("Expand the unseal cipher per call site instead of a shared hub."), ConfigOption.of("obfuscation.calls.native", "Calls: native calls", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.calls").moduleFilter().experimental().describe("Extend call obfuscation to plain (non-JNI) native calls. Best-effort: ambiguous or non-addressable callees are left in the clear."), ConfigOption.of("obfuscation.calls.merge", "Calls: merge hub", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.calls").moduleFilter().describe("Route calls through a per-signature dispatcher (no per-function symbol)."), ConfigOption.of("obfuscation.flatten", "Control-flow flattening", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.enable").moduleFilter().describe("Wrap method bodies in a flattened dispatch loop."), ConfigOption.of("obfuscation.jumps", "Computed jumps", OptionType.BOOLEAN).defaultValue(false).dependsOn("obfuscation.enable").moduleFilter().describe("Branchless-compare + register-indirect goto for branches."), ConfigOption.of("obfuscation.include", "Obfuscation scope", OptionType.INCLUSION_EXCLUSION).pairedWith("obfuscation.exclude").dependsOn("obfuscation.enable").describe("Global include/exclude patterns scoping every obfuscation module (class#method or intrinsic names). Exclude wins over include.")));
        items5.add(ConfigSchema.section("Anti-debug", ConfigOption.of("antidebug.enable", "Enable anti-debug", OptionType.BOOLEAN).defaultValue(false).describe("Master switch for load-time anti-debug / anti-agent checks."), ConfigOption.of("antidebug.native", "OS debugger probe", OptionType.BOOLEAN).defaultValue(true).dependsOn("antidebug.enable").describe("Detect a native debugger (IsDebuggerPresent / TracerPid / P_TRACED)."), ConfigOption.of("antidebug.agent", "Java agent detection", OptionType.BOOLEAN).defaultValue(true).dependsOn("antidebug.enable").describe("Detect -javaagent/-agentlib/JDWP and loaded agent modules (also trips on legitimate profilers).")));
        items5.add(ConfigSchema.section("Packer", ConfigOption.of("packer.enable", "Enable native packer", OptionType.BOOLEAN).defaultValue(false).describe("Stream-encrypt the native code section, decrypted in memory at JNI_OnLoad.")));
        items.add(new Tab("Protection", items5));
        ArrayList<Section> items6 = new ArrayList<Section>();
        items6.add(ConfigSchema.section("HotSpot intrinsics", ConfigOption.of("intrinsics.enable", "Enable intrinsics", OptionType.BOOLEAN).defaultValue(false).describe("Master switch for native intrinsic fast paths."), ConfigOption.of("intrinsics.hotspot.field", "Field access", OptionType.BOOLEAN).defaultValue(false).dependsOn("intrinsics.enable").trialRestricted().describe("Direct-memory primitive field get/put via decoded field offsets."), ConfigOption.of("intrinsics.hotspot.array", "Array access", OptionType.BOOLEAN).defaultValue(false).dependsOn("intrinsics.enable").trialRestricted().describe("Direct-memory array element access."), ConfigOption.of("intrinsics.hotspot.refs", "Reference stores", OptionType.BOOLEAN).experimental().defaultValue(false).dependsOn("intrinsics.enable").trialRestricted().describe("Direct-memory object-reference field stores (card-table collectors only)."), ConfigOption.of("intrinsics.hotspot.cast", "Cast fast path", OptionType.BOOLEAN).defaultValue(false).dependsOn("intrinsics.enable").trialRestricted().describe("Direct klass-compare checkcast/instanceof for final reference types."), ConfigOption.of("intrinsics.hotspot.only", "HotSpot-only build", OptionType.BOOLEAN).defaultValue(false).dependsOn("intrinsics.enable").trialRestricted().describe("Emit fast paths without JNI fallback; the load-time probe exits the process on a non-matching VM.")));
        items.add(new Tab("Intrinsics", items6));
        ArrayList<Section> items7 = new ArrayList<Section>();
        items7.add(ConfigSchema.section("Rust intrinsics", ConfigOption.of("rust.enable", "Enable Rust intrinsics", OptionType.BOOLEAN).defaultValue(false).describe("Enable user/*.rs intrinsics. Auto-detected when Rust sources are present."), ConfigOption.of("rust.version", "Rust version", OptionType.STRING).defaultValue("1.93.1").dependsOn("rust.enable").describe("Pinned Rust toolchain version to auto-download."), ConfigOption.of("rust.path", "Rust toolchain cache", OptionType.PATH).defaultValue("jvmtp-rust").dependsOn("rust.enable").directoryOnly().describe("Cache directory for the auto-managed Rust toolchain.")));
        items7.add(ConfigSchema.section("Android", ConfigOption.of("android.ndk", "NDK path", OptionType.PATH).directoryOnly().experimental().describe("Installed Android NDK, required when any *-android target is built."), ConfigOption.of("android.api", "API level", OptionType.INTEGER).defaultValue("21").experimental().describe("Android API level (minSdkVersion) the NDK targets are built against.")));
        items7.add(ConfigSchema.section("External", ConfigOption.of("compiler.vmp-support", "VMProtect support", OptionType.BOOLEAN).defaultValue(false).experimental().describe("Enable VMProtect integration")));
        items.add(new Tab("Advanced", items7));
        return new ConfigSchema(items);
    }

    public record Tab(String title, List<Section> sections) {
    }

    public record Section(String title, List<ConfigOption> options) {
    }
}
