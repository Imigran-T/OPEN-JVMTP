package dev.jvmtp.port;

import java.math.BigInteger;

public final class SelfTest {
    private static final BigInteger TWO_64 = BigInteger.ONE.shiftLeft(64);
    private static final BigInteger TWO_32 = BigInteger.ONE.shiftLeft(32);

    private static int checks;
    private static int failures;

    private SelfTest() {
    }

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) {
            failures++;
            System.out.println("FAIL: " + label);
        }
    }

    private static BigInteger unsigned(long value) {
        BigInteger converted = BigInteger.valueOf(value);
        return converted.signum() < 0 ? converted.add(TWO_64) : converted;
    }

    private static BigInteger unsignedInt(int value) {
        BigInteger converted = BigInteger.valueOf(value);
        return converted.signum() < 0 ? converted.add(TWO_32) : converted;
    }

    private static long refRotl64(long value, int distance) {
        int shift = distance & 63;
        long result = 0L;
        for (int i = 0; i < 64; i++) {
            int bit = (int) ((value >>> i) & 1L);
            result |= (long) bit << ((i + shift) & 63);
        }
        return result;
    }

    private static long refRotr64(long value, int distance) {
        int shift = distance & 63;
        long result = 0L;
        for (int i = 0; i < 64; i++) {
            int bit = (int) ((value >>> i) & 1L);
            result |= (long) bit << ((i - shift) & 63);
        }
        return result;
    }

    private static int refRotl32(int value, int distance) {
        int shift = distance & 31;
        int result = 0;
        for (int i = 0; i < 32; i++) {
            int bit = (value >>> i) & 1;
            result |= bit << ((i + shift) & 31);
        }
        return result;
    }

    private static int refRotr32(int value, int distance) {
        int shift = distance & 31;
        int result = 0;
        for (int i = 0; i < 32; i++) {
            int bit = (value >>> i) & 1;
            result |= bit << ((i - shift) & 31);
        }
        return result;
    }

    private static void testUnsignedMath() {
        long[] edges = {
            0L, 1L, 2L, 3L, 255L, 256L, 65535L, 65536L,
            0x7FFFFFFFL, 0x80000000L, 0xFFFFFFFFL, 0x100000000L,
            Long.MAX_VALUE, Long.MIN_VALUE, -1L, -2L, -256L,
            0x123456789ABCDEFL, -0x123456789ABCDEFL
        };
        int[] radices = {2, 8, 10, 16, 36};
        int[] distances = {0, 1, 7, 15, 31, 32, 33, 63, 64, 65, -1, -33};

        for (long dividend : edges) {
            for (long divisor : edges) {
                if (divisor == 0L) {
                    continue;
                }
                BigInteger expectedQuotient = unsigned(dividend).divide(unsigned(divisor));
                BigInteger expectedRemainder = unsigned(dividend).mod(unsigned(divisor));
                check(U64.divideUnsigned(dividend, divisor) == expectedQuotient.longValue(), "divideUnsigned edge");
                check(U64.remainderUnsigned(dividend, divisor) == expectedRemainder.longValue(), "remainderUnsigned edge");
            }
            for (long right : edges) {
                int expectedComparison = unsigned(dividend).compareTo(unsigned(right));
                check(Integer.signum(U64.compareUnsigned(dividend, right)) == Integer.signum(expectedComparison), "compareUnsigned edge");
            }
            for (int radix : radices) {
                check(U64.toUnsignedString(dividend, radix).equals(unsigned(dividend).toString(radix)), "toUnsignedString edge");
            }
            for (int distance : distances) {
                check(U64.shiftRightUnsigned(dividend, distance) == unsigned(dividend).shiftRight(distance & 63).longValue(), "ushr edge");
                check(U64.rotateLeft(dividend, distance) == refRotl64(dividend, distance), "rotateLeft edge");
                check(U64.rotateRight(dividend, distance) == refRotr64(dividend, distance), "rotateRight edge");
                check(Obf.rotl64(dividend, distance) == refRotl64(dividend, distance), "obf rotl64 edge");
                check(Obf.rotr64(dividend, distance) == refRotr64(dividend, distance), "obf rotr64 edge");
            }
            for (int position = 0; position < 8; position++) {
                int expectedByte = unsigned(dividend).shiftRight(position * 8).and(BigInteger.valueOf(255)).intValue();
                check(U64.byteAt(dividend, position) == expectedByte, "byteAt edge");
            }
            for (int position = 0; position < 4; position++) {
                int expectedWord = unsigned(dividend).shiftRight(position * 16).and(BigInteger.valueOf(65535)).intValue();
                check(U64.wordAt(dividend, position) == expectedWord, "wordAt edge");
            }
            for (int position = 0; position < 2; position++) {
                int expectedDword = unsigned(dividend).shiftRight(position * 32).and(TWO_32.subtract(BigInteger.ONE)).intValue();
                check(U64.dwordAt(dividend, position) == expectedDword, "dwordAt edge");
            }
            int lowByte = unsigned(dividend).and(BigInteger.valueOf(255)).intValue();
            int signedByte = lowByte >= 128 ? lowByte - 256 : lowByte;
            int lowWord = unsigned(dividend).and(BigInteger.valueOf(65535)).intValue();
            int signedWord = lowWord >= 32768 ? lowWord - 65536 : lowWord;
            check(U64.castU8(dividend) == lowByte, "castU8 edge");
            check(U64.castI8(dividend) == signedByte, "castI8 edge");
            check(U64.castU16(dividend) == lowWord, "castU16 edge");
            check(U64.castI16(dividend) == signedWord, "castI16 edge");
            check(U64.castChar16(dividend) == (char) lowWord, "castChar16 edge");
            int lowDword = unsigned(dividend).mod(TWO_32).intValue();
            check(U64.castU32(dividend) == lowDword, "castU32 edge");
            check(U64.castI32(dividend) == (long) lowDword, "castI32 edge");
        }

        long state = 0x2545F4914F6CDD1DL;
        for (int iteration = 0; iteration < 3000; iteration++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            long left = state;
            state = state * 6364136223846793005L + 1442695040888963407L;
            long right = state;
            if (right != 0L) {
                check(U64.divideUnsigned(left, right) == unsigned(left).divide(unsigned(right)).longValue(), "divideUnsigned random");
                check(U64.remainderUnsigned(left, right) == unsigned(left).mod(unsigned(right)).longValue(), "remainderUnsigned random");
                check(U64.divideUnsignedInt((int) left, (int) right) == unsignedInt((int) left).divide(unsignedInt((int) right)).intValue(), "divideUnsignedInt random");
                check(U64.remainderUnsignedInt((int) left, (int) right) == unsignedInt((int) left).mod(unsignedInt((int) right)).intValue(), "remainderUnsignedInt random");
                check(Integer.signum(U64.compareUnsignedInt((int) left, (int) right)) == Integer.signum(unsignedInt((int) left).compareTo(unsignedInt((int) right))), "compareUnsignedInt random");
            }
            check(U64.addBitIdentical(left, right) == unsigned(left).add(unsigned(right)).longValue(), "addBitIdentical random");
            check(U64.multiplyBitIdentical(left, right) == unsigned(left).multiply(unsigned(right)).longValue(), "multiplyBitIdentical random");
            check(U64.addBitIdenticalInt((int) left, (int) right) == (int) (left + right), "addBitIdenticalInt random");
            check(U64.multiplyBitIdenticalInt((int) left, (int) right) == (int) (left * right), "multiplyBitIdenticalInt random");
            int distance = (int) (right & 63L);
            check(U64.rotateLeft(left, distance) == refRotl64(left, distance), "rotateLeft random");
            check(U64.rotateRight(left, distance) == refRotr64(left, distance), "rotateRight random");
            check(U64.rotateLeftInt((int) left, distance) == refRotl32((int) left, distance), "rotateLeftInt random");
            check(U64.rotateRightInt((int) left, distance) == refRotr32((int) left, distance), "rotateRightInt random");
            check(U64.shiftRightUnsignedInt((int) left, distance) == (int) left >>> distance, "ushrInt random");
            check(U64.parseUnsignedLong(U64.toUnsignedString(left, 10)) == left, "parse decimal roundtrip");
            check(U64.parseUnsignedLong(U64.toUnsignedString(left, 16), 16) == left, "parse hex roundtrip");
            check(U64.parseUnsignedInt(U64.toUnsignedStringInt((int) left, 16), 16) == (int) left, "parseUnsignedInt roundtrip");
        }

        check(U64.parseUnsignedLong("18446744073709551615") == -1L, "parse ULLONG_MAX");
        check(U64.parseUnsignedLong("18446744073709551616") == -1L, "parse above ULLONG_MAX saturates");
        check(U64.parseUnsignedLong("340282366920938463463374607431768211456") == -1L, "parse far above ULLONG_MAX saturates");
        check(U64.parseUnsignedLong("-1") == -1L, "parse negative one");
        check(U64.parseUnsignedLong("-2") == -2L, "parse negative two");
        check(U64.parseUnsignedLong("0xFFFFFFFFFFFFFFFF", 16) == -1L, "parse 0x prefixed max");
        check(U64.parseUnsignedLong("  745", 10) == 745L, "parse leading whitespace");
        check(U64.parseUnsignedInt("4294967296") == -1, "parseUnsignedInt saturates");
        check(U64.parseUnsignedInt("-1") == -1, "parseUnsignedInt negative");
        check(U64.toUnsignedHex(-1L).equals("ffffffffffffffff"), "toUnsignedHex long");
        check(U64.toUnsignedHexInt(-1).equals("ffffffff"), "toUnsignedHexInt");
    }

    private static void testObf() {
        long state = 0x9E3779B97F4A7C15L;
        for (int iteration = 0; iteration < 2000; iteration++) {
            state = state * 6364136223846793005L + 1442695040888963407L;
            int x = (int) state;
            state = state * 6364136223846793005L + 1442695040888963407L;
            int maskA = (int) state;
            state = state * 6364136223846793005L + 1442695040888963407L;
            int maskB = (int) state;

            BigInteger p = unsignedInt(x ^ maskA);
            BigInteger q = unsignedInt(x ^ maskB);
            int expectedXorAddSub = p.add(q).subtract(p.and(q).shiftLeft(1).add(p.xor(q))).mod(TWO_32).intValue();
            check(Obf.xorAsAddSub(x, maskA, maskB) == expectedXorAddSub, "xorAsAddSub expression");
            check(Obf.xorAsAddSub(x, maskA, maskB) == 0, "xorAsAddSub identity zero");

            int masked = x ^ maskB;
            check(Obf.xorParity(x, maskB) == (unsignedInt(masked).multiply(unsignedInt(masked + 1)).and(BigInteger.ONE)).intValue(), "xorParity expression");
            check(Obf.xorParity(x, maskB) == 0, "xorParity identity zero");

            int distance = (int) (state & 63L);
            check(Obf.rotl32(x, distance) == refRotl32(x, distance), "obf rotl32 random");
            check(Obf.rotr32(x, distance) == refRotr32(x, distance), "obf rotr32 random");

            int high = x & 0xFFFF;
            int low = maskA & 0xFFFF;
            check(Obf.pair16(high, low) == ((high << 8) | (low & 0xFF)), "pair16");
            check(Obf.pair32(high, low) == ((high << 16) | (low & 0xFFFF)), "pair32");
            long expectedPair64 = unsigned(high).shiftLeft(32).or(unsigned(low).and(TWO_32.subtract(BigInteger.ONE))).longValue();
            check(Obf.pair64(high, low) == expectedPair64, "pair64");

            int selector = Obf.selectorOf(x, maskA);
            check(selector == ((x ^ maskA) & 0xF), "selectorOf");
            long expectedSum = (long) (selector + 3) * (long) (selector + 2) / 2L;
            check(Obf.triangularSelectorSum(selector) == expectedSum, "triangularSelectorSum");
            check(Obf.triangularTailCount(selector) == ((selector + 3) & 3), "triangularTailCount");
        }

        for (int input = 0; input < 256; input++) {
            for (int mask = 0; mask < 256; mask++) {
                int selector = (input ^ mask) & 0xF;
                int expected = refAccumulator(selector);
                check(Obf.accumulatorFinalXor(selector) == expected, "accumulatorFinalXor");
            }
        }

        for (int word = -200; word <= 200; word++) {
            BigInteger unsignedWord = unsignedInt(word);
            BigInteger packed = unsignedWord.shiftLeft(32).or(unsignedWord);
            check(Obf.foldShift11(word) == packed.shiftRight(11).mod(TWO_32).longValue(), "foldShift11");
            int reference = word;
            for (int i = 0; i < 6; i++) {
                reference ^= reference << (i + 1);
            }
            check(Obf.foldSeed(word, 6) == reference, "foldSeed");
        }

        int[] chain = {0x11223344, -1, 0x7F00FF00, Integer.MIN_VALUE};
        int[] chained = Obf.xorChainForward(chain);
        check(chained[0] == (chain[0] ^ chain[1]), "xorChainForward 0");
        check(chained[1] == (chain[1] ^ chain[2]), "xorChainForward 1");
        check(chained[2] == (chain[2] ^ chain[3]), "xorChainForward 2");
        check(chained[3] == chain[3], "xorChainForward 3");
    }

    private static int refAccumulator(int selector) {
        int selectorSum = ((selector + 3) * (selector + 2)) >>> 1;
        int accumulator = 0;
        int tailCount = (selector + 3) & 3;
        int loopIndex = 0;
        if (selector == 0) {
            if (tailCount == 0) {
                return accumulator ^ selectorSum;
            }
        } else {
            int loopBound = (selector + 3) & 0xFFFFFFFC;
            do {
                accumulator += loopIndex + loopIndex + loopIndex + loopIndex + 1 + 2 + 3;
                loopIndex += 4;
            } while (loopBound != loopIndex);
        }
        while (tailCount != 0) {
            accumulator += loopIndex++;
            tailCount--;
        }
        return accumulator ^ selectorSum;
    }

    private static int refWalkStep(int previous, int current, int rotationA, int rotationB, int key, boolean even) {
        int rotated = refRotl32(current, even ? rotationA : rotationB);
        return even ? previous ^ (current + rotated) ^ key : previous - ((current + rotated) ^ key);
    }

    private static int[] refLoopRound(int stateA, int stateB, int key, int rotationA, int rotationB, int keyDelta) {
        int mix = (stateA + refRotl32(stateA, rotationA)) ^ key ^ stateB;
        int halfKey = key + keyDelta;
        int mixed = stateA - (halfKey ^ (mix + refRotl32(mix, rotationB)));
        int nextStateB = (mixed + refRotl32(mixed, rotationA)) ^ halfKey ^ mix;
        int nextKey = halfKey + keyDelta;
        int nextStateA = mixed - (nextKey ^ (nextStateB + refRotl32(nextStateB, rotationB)));
        return new int[]{nextStateA, nextStateB, nextKey, mix, mixed};
    }

    private static void testPrngWalk() {
        int[][] parameters = {
            {0x12345678, 0x9ABCDEF0, 7, 25, 0x3E88FDF5, 0x3CF35941},
            {-1, 0, 6, 30, 0x206AD5AF, 0x0E6DCDCF},
            {0, 1, 8, 27, 0xBC96A057, 0x0CBE18E3},
            {Integer.MIN_VALUE, Integer.MAX_VALUE, 5, 26, 0x4BA7A45C, (int) 0x1309813863L},
            {42, -42, 3, 29, 0x7FFFFFFF, 0x9E3779B9}
        };
        for (int[] p : parameters) {
            Prng generator = new Prng(p[0], p[1], p[2], p[3], p[4], p[5]);
            int previous = p[1];
            int current = p[0];
            int key = p[4];
            for (int step = 0; step < 400; step++) {
                boolean even = (step & 1) == 0;
                int expected = refWalkStep(previous, current, p[2], p[3], key, even);
                check(generator.peek() == expected, "walk peek");
                check(generator.peek() == expected, "walk peek stable");
                check(generator.index() == (long) step, "walk index after peek");
                int produced = generator.next();
                check(produced == expected, "walk next");
                previous = current;
                current = expected;
                key += p[5];
                check(generator.stateA() == current, "walk stateA");
                check(generator.stateB() == previous, "walk stateB");
                check(generator.key() == key, "walk key");
            }
        }

        long seed = 0x0123456789ABCDEFL;
        Prng seeded = new Prng(seed);
        Prng explicit = new Prng((int) seed, (int) (seed >>> 32), 7, 25, 0x3E88FDF5, 0x3CF35941);
        for (int i = 0; i < 100; i++) {
            check(seeded.next() == explicit.next(), "seed constructor matches explicit");
        }
    }

    private static void testPrngLoop() {
        int[][] parameters = {
            {0x12345678, 0x9ABCDEF0, 5, 26, -2119101541, 1309813863},
            {-1, 42, 3, 29, 1279171332, -339398771},
            {0, Integer.MIN_VALUE, 7, 22, 0x3E88FDF5, 261493727},
            {12345, 67890, 11, 17, 0, 1}
        };
        for (int[] p : parameters) {
            Prng.Loop generator = new Prng.Loop(p[0], p[1], p[2], p[3], p[4], p[5]);
            int stateA = p[0];
            int stateB = p[1];
            int key = p[4];
            for (int step = 0; step < 400; step++) {
                int[] expected = refLoopRound(stateA, stateB, key, p[2], p[3], p[5]);
                Prng.Loop.Round peeked = generator.peekRound();
                check(peeked.stateA() == expected[0], "loop peek stateA");
                check(peeked.stateB() == expected[1], "loop peek stateB");
                check(peeked.key() == expected[2], "loop peek key");
                check(peeked.mix() == expected[3], "loop peek mix");
                check(peeked.mixed() == expected[4], "loop peek mixed");
                check(generator.peek() == expected[0], "loop peek");
                Prng.Loop.Round round = generator.nextRound();
                check(round.stateA() == expected[0], "loop nextRound stateA");
                check(round.stateB() == expected[1], "loop nextRound stateB");
                check(round.key() == expected[2], "loop nextRound key");
                check(round.mix() == expected[3], "loop nextRound mix");
                check(round.mixed() == expected[4], "loop nextRound mixed");
                check(generator.stateA() == expected[0], "loop committed stateA");
                check(generator.stateB() == expected[1], "loop committed stateB");
                check(generator.key() == expected[2], "loop committed key");
                stateA = expected[0];
                stateB = expected[1];
                key = expected[2];
            }
        }
        long seed = 0xFEDCBA9876543210L;
        Prng.Loop seeded = new Prng.Loop(seed);
        Prng.Loop explicit = new Prng.Loop((int) seed, (int) (seed >>> 32), 5, 26, -2119101541, 1309813863);
        for (int i = 0; i < 100; i++) {
            check(seeded.next() == explicit.next(), "loop seed constructor matches explicit");
        }
    }

    public static void main(String[] args) {
        testUnsignedMath();
        testObf();
        testPrngWalk();
        testPrngLoop();
        System.out.println("checks=" + checks + " failures=" + failures);
        if (failures != 0) {
            System.out.println("FAIL");
            System.exit(1);
        }
        System.out.println("PASS");
    }
}
