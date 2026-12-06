package dev.jvmtp.port;

public final class Prng {
    private int stateA;
    private int stateB;
    private int rotationA;
    private int rotationB;
    private int key;
    private final int keyDelta;
    private long index;

    public Prng(long seed) {
        this((int) seed, (int) (seed >>> 32), 7, 25, 0x3E88FDF5, 0x3CF35941);
    }

    public Prng(int stateA, int stateB, int rotationA, int rotationB, int key0, int keyDelta) {
        this.stateA = stateA;
        this.stateB = stateB;
        this.rotationA = rotationA;
        this.rotationB = rotationB;
        this.key = key0;
        this.keyDelta = keyDelta;
        this.index = 0L;
    }

    private static int step(int previous, int current, int rotation, int keyValue, boolean even) {
        int rotated = Obf.rotl32(current, rotation);
        return even ? previous ^ (current + rotated) ^ keyValue : previous - ((current + rotated) ^ keyValue);
    }

    public int peek() {
        boolean even = (index & 1L) == 0L;
        return step(stateB, stateA, even ? rotationA : rotationB, key, even);
    }

    public int next() {
        boolean even = (index & 1L) == 0L;
        int produced = step(stateB, stateA, even ? rotationA : rotationB, key, even);
        stateB = stateA;
        stateA = produced;
        key += keyDelta;
        index++;
        return produced;
    }

    public int stateA() {
        return stateA;
    }

    public int stateB() {
        return stateB;
    }

    public int key() {
        return key;
    }

    public long index() {
        return index;
    }

    public static final class Loop {
        public record Round(int stateA, int stateB, int key, int mix, int mixed) {
        }

        private int stateA;
        private int stateB;
        private int key;
        private final int rotationA;
        private final int rotationB;
        private final int keyDelta;

        public Loop(long seed) {
            this((int) seed, (int) (seed >>> 32), 5, 26, -2119101541, 1309813863);
        }

        public Loop(int stateA, int stateB, int rotationA, int rotationB, int key0, int keyDelta) {
            this.stateA = stateA;
            this.stateB = stateB;
            this.rotationA = rotationA;
            this.rotationB = rotationB;
            this.key = key0;
            this.keyDelta = keyDelta;
        }

        private Round compute() {
            int mix = (stateA + Obf.rotl32(stateA, rotationA)) ^ key ^ stateB;
            int nextKeyHalf = key + keyDelta;
            int mixed = stateA - (nextKeyHalf ^ (mix + Obf.rotl32(mix, rotationB)));
            int nextStateB = (mixed + Obf.rotl32(mixed, rotationA)) ^ nextKeyHalf ^ mix;
            int nextKey = nextKeyHalf + keyDelta;
            int nextStateA = mixed - (nextKey ^ (nextStateB + Obf.rotl32(nextStateB, rotationB)));
            return new Round(nextStateA, nextStateB, nextKey, mix, mixed);
        }

        public Round peekRound() {
            return compute();
        }

        public Round nextRound() {
            Round round = compute();
            stateA = round.stateA();
            stateB = round.stateB();
            key = round.key();
            return round;
        }

        public int peek() {
            return compute().stateA();
        }

        public int next() {
            return nextRound().stateA();
        }

        public int stateA() {
            return stateA;
        }

        public int stateB() {
            return stateB;
        }

        public int key() {
            return key;
        }
    }
}
