package me.jumanji144.jvmtp.integrator;

public final class PackerKdf {
    public static final String TAG_PACK = "pack";

    private static final int[] K = {
            0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5,
            0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
            0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3,
            0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
            0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc,
            0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
            0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7,
            0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
            0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13,
            0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
            0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3,
            0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
            0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5,
            0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
            0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208,
            0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
    };

    private PackerKdf() {
    }

    public static int[] fromLicenseRoot(byte[] bytes) {
        byte[] digest = sha256(bytes);
        int[] seed = toWords(digest);
        long mix = 0x9E3779B97F4A7C15L;
        for (int word : seed) {
            mix ^= Integer.toUnsignedLong(word) * 0xBF58476D1CE4E5B9L;
            mix ^= mix >>> 12;
            mix *= 0x94D049BB133111EBL;
            mix ^= mix >>> 27;
        }
        int[] words = new int[4];
        for (int i = 0; i < words.length; i++) {
            mix ^= mix >>> 12;
            mix *= 0x94D049BB133111EBL;
            mix ^= mix >>> 27;
            words[i] = (int) mix;
        }
        return words;
    }

    public static int[] standalone() {
        byte[] seed = {
                'j', 'v', 'm', 't', 'p', '-', 's', 't',
                'a', 'n', 'd', 'a', 'l', 'o', 'n', 'e'
        };
        return fromLicenseRoot(seed);
    }

    private static int[] toWords(byte[] bytes) {
        int wordCount = (bytes.length + 3) >>> 2;
        int[] words = new int[wordCount];
        for (int i = 0; i < bytes.length; i++) {
            words[i >>> 2] |= (bytes[i] & 0xFF) << (24 - ((i & 3) << 3));
        }
        return words;
    }

    private static byte[] sha256(byte[] bytes) {
        int[] state = {
                0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
                0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
        };
        int paddedLength = ((bytes.length + 8) >>> 6 << 6) + 64;
        byte[] message = new byte[paddedLength];
        System.arraycopy(bytes, 0, message, 0, bytes.length);
        message[bytes.length] = (byte) 0x80;
        long bitLength = (long) bytes.length * 8L;
        for (int i = 0; i < 8; i++) {
            message[paddedLength - 1 - i] = (byte) (bitLength >>> (i << 3));
        }
        int[] w = new int[64];
        for (int offset = 0; offset < paddedLength; offset += 64) {
            for (int i = 0; i < 16; i++) {
                int at = offset + (i << 2);
                w[i] = ((message[at] & 0xff) << 24)
                        | ((message[at + 1] & 0xff) << 16)
                        | ((message[at + 2] & 0xff) << 8)
                        | (message[at + 3] & 0xff);
            }
            for (int i = 16; i < 64; i++) {
                int x = w[i - 15];
                int y = w[i - 2];
                int s0 = Integer.rotateRight(x, 7) ^ Integer.rotateRight(x, 18) ^ (x >>> 3);
                int s1 = Integer.rotateRight(y, 17) ^ Integer.rotateRight(y, 19) ^ (y >>> 10);
                w[i] = w[i - 16] + s0 + w[i - 7] + s1;
            }
            int a = state[0];
            int b = state[1];
            int c = state[2];
            int d = state[3];
            int e = state[4];
            int f = state[5];
            int g = state[6];
            int h = state[7];
            for (int i = 0; i < 64; i++) {
                int s1 = Integer.rotateRight(e, 6) ^ Integer.rotateRight(e, 11) ^ Integer.rotateRight(e, 25);
                int choose = e & f ^ ~e & g;
                int temp1 = h + s1 + choose + K[i] + w[i];
                int s0 = Integer.rotateRight(a, 2) ^ Integer.rotateRight(a, 13) ^ Integer.rotateRight(a, 22);
                int majority = a & b ^ a & c ^ b & c;
                int temp2 = s0 + majority;
                h = g;
                g = f;
                f = e;
                e = d + temp1;
                d = c;
                c = b;
                b = a;
                a = temp1 + temp2;
            }
            state[0] += a;
            state[1] += b;
            state[2] += c;
            state[3] += d;
            state[4] += e;
            state[5] += f;
            state[6] += g;
            state[7] += h;
        }
        byte[] digest = new byte[32];
        for (int i = 0; i < 8; i++) {
            int word = state[i];
            digest[i << 2] = (byte) (word >>> 24);
            digest[(i << 2) + 1] = (byte) (word >>> 16);
            digest[(i << 2) + 2] = (byte) (word >>> 8);
            digest[(i << 2) + 3] = (byte) word;
        }
        return digest;
    }
}
