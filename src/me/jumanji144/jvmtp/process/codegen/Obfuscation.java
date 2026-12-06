package me.jumanji144.jvmtp.process.codegen;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.function.Supplier;
import me.jumanji144.jvmtp.config.ObfuscationFilter;

public final class Obfuscation {
    private static volatile boolean enabled;
    private static volatile boolean constants;
    private static volatile boolean constantsMba;
    private static volatile boolean arithmetic;
    private static volatile boolean predicates;
    private static volatile boolean predicatesIndirect;
    private static volatile boolean strings;
    private static volatile boolean calls;
    private static volatile boolean callsInline;
    private static volatile boolean callsNative;
    private static volatile boolean callsMerge;
    private static volatile boolean flatten;
    private static volatile boolean jumps;
    private static final EnumMap<Module, ObfuscationFilter> filters = new EnumMap<Module, ObfuscationFilter>(Module.class);
    private static final ThreadLocal<EnumSet<Module>> activeModules = ThreadLocal.withInitial(new Supplier<EnumSet<Module>>() {
        public EnumSet<Module> get() {
            return Obfuscation.lambda$static$0();
        }
    });
    private static volatile int KEY32;
    private static volatile long KEY64;

    private Obfuscation() {
    }

    public static void setFilter(Module module, ObfuscationFilter filter) {
        filters.put(module, filter);
    }

    public static boolean filterPassAll(Module module) {
        ObfuscationFilter filter = filters.get(module);
        return filter == null || filter.isPassAll();
    }

    public static boolean acceptsFunction(Module module, String functionName) {
        ObfuscationFilter filter = filters.get(module);
        return filter == null || filter.acceptsFunction(functionName);
    }

    public static void beginMethod(String className, String methodName) {
        EnumSet<Module> modules = EnumSet.noneOf(Module.class);
        if (enabled) {
            for (Module module : Module.values()) {
                if (globalEnabled(module)) {
                    ObfuscationFilter filter = filters.get(module);
                    if (filter == null || filter.isPassAll() || filter.acceptsMethod(className, methodName)) {
                        modules.add(module);
                    }
                }
            }
        }
        activeModules.set(modules);
    }

    public static void endMethod() {
        activeModules.remove();
    }

    private static boolean active(Module module) {
        EnumSet<Module> modules = activeModules.get();
        return modules != null && modules.contains(module);
    }

    private static boolean globalEnabled(Module module) {
        switch (module) {
            case CONSTANTS:
                return constants;
            case CONSTANTS_MBA:
                return constantsMba;
            case ARITHMETIC:
                return arithmetic;
            case PREDICATES:
                return predicates;
            case PREDICATES_INDIRECT:
                return predicatesIndirect;
            case STRINGS:
                return strings;
            case CALLS:
                return calls;
            case CALLS_INLINE:
                return callsInline;
            case CALLS_NATIVE:
                return callsNative;
            case CALLS_MERGE:
                return callsMerge;
            case FLATTEN:
                return flatten;
            case JUMPS:
                return jumps;
            default:
                return false;
        }
    }

    public static void setKeys(int index, long index2) {
        KEY32 = index;
        KEY64 = index2;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static void setConstants(boolean flag) {
        constants = flag;
    }

    public static void setConstantsMba(boolean flag) {
        constantsMba = flag;
    }

    public static void setStrings(boolean flag) {
        strings = flag;
    }

    public static void setCalls(boolean flag) {
        calls = flag;
    }

    public static void setCallsInline(boolean flag) {
        callsInline = flag;
    }

    public static void setCallsNative(boolean flag) {
        callsNative = flag;
    }

    public static void setCallsMerge(boolean flag) {
        callsMerge = flag;
    }

    public static void setFlatten(boolean flag) {
        flatten = flag;
    }

    public static void setJumps(boolean flag) {
        jumps = flag;
    }

    public static void setArithmetic(boolean flag) {
        arithmetic = flag;
    }

    public static void setPredicates(boolean flag) {
        predicates = flag;
    }

    public static void setPredicatesIndirect(boolean flag) {
        predicatesIndirect = flag;
    }

    public static boolean enabled() {
        return enabled;
    }

    public static boolean constants() {
        return active(Module.CONSTANTS);
    }

    public static boolean constantsMba() {
        return active(Module.CONSTANTS_MBA);
    }

    public static boolean strings() {
        return active(Module.STRINGS);
    }

    public static boolean calls() {
        return active(Module.CALLS);
    }

    public static boolean callsInline() {
        return active(Module.CALLS_INLINE);
    }

    public static boolean callsNative() {
        return active(Module.CALLS_NATIVE);
    }

    public static boolean callsMerge() {
        return active(Module.CALLS_MERGE);
    }

    public static boolean flatten() {
        return active(Module.FLATTEN);
    }

    public static boolean jumps() {
        return active(Module.JUMPS);
    }

    public static boolean arithmetic() {
        return active(Module.ARITHMETIC);
    }

    public static boolean predicates() {
        return active(Module.PREDICATES);
    }

    public static boolean predicatesIndirect() {
        return active(Module.PREDICATES_INDIRECT);
    }

    public static boolean needsRuntime() {
        return strings() || calls() || callsInline() || callsNative() || callsMerge();
    }

    public static boolean needsHeader() {
        return constants() || constantsMba() || arithmetic() || predicates()
                || predicatesIndirect() || flatten() || jumps();
    }

    public static int key32() {
        return KEY32;
    }

    public static long key64() {
        return KEY64;
    }

    private static EnumSet lambda$static$0() {
        return EnumSet.noneOf(Module.class);
    }

    private static void initNative() {
    }

    public static enum Module {
        CONSTANTS,
        CONSTANTS_MBA,
        ARITHMETIC,
        PREDICATES,
        PREDICATES_INDIRECT,
        STRINGS,
        CALLS,
        CALLS_INLINE,
        CALLS_NATIVE,
        CALLS_MERGE,
        FLATTEN,
        JUMPS;

        private static void initNativeModule() {
        }
    }
}
