package me.jumanji144.jvmtp.process.codegen;

public enum Module {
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

    static {
        initNativeModule();
    }

    private static void initNativeModule() {
    }
}
