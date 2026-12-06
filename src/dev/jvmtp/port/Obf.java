package dev.jvmtp.port;

public final class Obf {
    private Obf() {
    }

    public static int rotl32(int value, int distance) {
        int shift = distance & 31;
        return shift == 0 ? value : (value << shift) | (value >>> (32 - shift));
    }

    public static int rotr32(int value, int distance) {
        int shift = distance & 31;
        return shift == 0 ? value : (value >>> shift) | (value << (32 - shift));
    }

    public static long rotl64(long value, int distance) {
        int shift = distance & 63;
        return shift == 0 ? value : (value << shift) | (value >>> (64 - shift));
    }

    public static long rotr64(long value, int distance) {
        int shift = distance & 63;
        return shift == 0 ? value : (value >>> shift) | (value << (64 - shift));
    }

    public static int pair16(int high, int low) {
        return (high << 8) | (low & 0xFF);
    }

    public static int pair32(int high, int low) {
        return (high << 16) | (low & 0xFFFF);
    }

    public static long pair64(long high, long low) {
        return (high << 32) | (low & 0xFFFFFFFFL);
    }

    public static int xorAsAddSub(int x, int maskA, int maskB) {
        return (x ^ maskA) + (x ^ maskB) - (2 * ((x ^ maskB) & (x ^ maskA)) + (x ^ maskB ^ x ^ maskA));
    }

    public static int xorParity(int x, int mask) {
        int masked = x ^ mask;
        return (masked * (masked + 1)) & 1;
    }

    public static int selectorOf(int input, int mask) {
        return (input ^ mask) & 0xF;
    }

    public static long triangularSelectorSum(int selector) {
        return ((long) (selector + 3) * (long) (selector + 2)) >>> 1;
    }

    public static int triangularTailCount(int selector) {
        return (selector + 3) & 3;
    }

    public static int accumulatorFinalXor(int selector) {
        int tail = (selector + 3) & 3;
        int loopBound = (selector + 3) & 0xFFFFFFFC;
        int accumulator = 0;
        int loopIndex = 0;
        if (selector != 0) {
            while (loopBound != loopIndex) {
                accumulator += loopIndex + loopIndex + loopIndex + loopIndex + 1 + 2 + 3;
                loopIndex += 4;
            }
        }
        while (tail != 0) {
            accumulator += loopIndex++;
            tail--;
        }
        return accumulator ^ (int) triangularSelectorSum(selector);
    }

    public static long foldShift11(int word) {
        long packed = pair64((long) word & 0xFFFFFFFFL, (long) word & 0xFFFFFFFFL);
        return (packed >>> 11) & 0xFFFFFFFFL;
    }

    public static int foldSeed(int seed, int rounds) {
        int value = seed;
        for (int i = 0; i < rounds; i++) {
            value ^= value << (i + 1);
        }
        return value;
    }

    public static int[] xorChainForward(int[] source) {
        if (source == null || source.length < 4) {
            throw new IllegalArgumentException("source must hold at least four words");
        }
        int[] result = {source[0], source[1], source[2], source[3]};
        for (int i = 0; i < 3; i++) {
            result[i] ^= result[i + 1];
        }
        return result;
    }
}
