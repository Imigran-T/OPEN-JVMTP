package me.jumanji144.jvmtp.generated;

public final class GeneratedClass33 {

    private static int integrityHash;

    private GeneratedClass33() {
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
            long pair = ((long) (nextDispatchStep ^ 0xA5A5A5A5) << 32)
                    | (nextDispatchStep ^ 0xA5A5A5A5) & 0xFFFFFFFFL;
            int mixed = (int) ((-1640531535L * (pair >>> 3)) >>> 32);
            accumulator ^= mixed ^ roundAccumulator;
        }
        integrityHash = accumulator;
    }
}
