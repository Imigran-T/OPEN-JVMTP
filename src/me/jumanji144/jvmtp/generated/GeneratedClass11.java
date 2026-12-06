package me.jumanji144.jvmtp.generated;

public final class GeneratedClass11 {

    private static int integrityHash;

    private GeneratedClass11() {
    }

    public static void verifyIntegrity() {
        int accumulator = 2028343767;
        for (int dispatchStep = 0; dispatchStep < 0x31D6; dispatchStep++) {
            int nextDispatchStep = dispatchStep + 1;
            for (int innerLoopStep = 0; innerLoopStep <= 4; innerLoopStep++) {
                accumulator += (2 * accumulator) ^ (nextDispatchStep + innerLoopStep + 1);
            }
            int roundAccumulator = nextDispatchStep ^ 0x78E611D7;
            int roundCountdown = 24;
            while (roundCountdown != 0) {
                roundAccumulator ^= 8 * roundAccumulator;
                roundAccumulator += (roundAccumulator >>> 1) | 1;
                roundCountdown -= 1;
            }
            int fnv = nextDispatchStep ^ 0x811C9DC5;
            int mixed = (16777619 * fnv) ^ ((16777619 * fnv) >>> 16);
            accumulator ^= mixed ^ roundAccumulator;
        }
        integrityHash = accumulator;
    }
}
