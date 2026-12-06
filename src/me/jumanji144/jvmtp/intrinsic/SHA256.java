package me.jumanji144.jvmtp.intrinsic;

public final class SHA256 {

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

    private SHA256() {
    }

    private static int rotr(int value, int amount) {
        return value >>> amount | value << (32 - amount);
    }

    private static int wordAt(byte[] data, int offset) {
        return ((data[offset] & 0xff) << 24)
                | ((data[offset + 1] & 0xff) << 16)
                | ((data[offset + 2] & 0xff) << 8)
                | (data[offset + 3] & 0xff);
    }

    private static void compress(int[] state, byte[] block, int offset) {
        int[] w = new int[64];
        for (int i = 0; i < 16; i++) {
            w[i] = wordAt(block, offset + i * 4);
        }
        for (int i = 16; i < 64; i++) {
            int s0 = rotr(w[i - 15], 7) ^ rotr(w[i - 15], 18) ^ (w[i - 15] >>> 3);
            int s1 = rotr(w[i - 2], 17) ^ rotr(w[i - 2], 19) ^ (w[i - 2] >>> 10);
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
            int s1 = rotr(e, 6) ^ rotr(e, 11) ^ rotr(e, 25);
            int choose = e & f ^ ~e & g;
            int temp1 = h + s1 + choose + K[i] + w[i];
            int s0 = rotr(a, 2) ^ rotr(a, 13) ^ rotr(a, 22);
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

    public static void sha256(byte[] bytes, int index) {
        int length = index;
        if (length < 0) {
            length = 0;
        }
        if (length > bytes.length) {
            length = bytes.length;
        }
        int[] state = {
                0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
                0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
        };
        int bitLength = length * 8;
        int paddedLength = ((length + 8) / 64 + 1) * 64;
        byte[] message = new byte[paddedLength];
        System.arraycopy(bytes, 0, message, 0, length);
        message[length] = (byte) 0x80;
        int writeAt = paddedLength - 8;
        message[writeAt] = (byte) (bitLength >>> 24);
        message[writeAt + 1] = (byte) (bitLength >>> 16);
        message[writeAt + 2] = (byte) (bitLength >>> 8);
        message[writeAt + 3] = (byte) bitLength;
        for (int offset = 0; offset < paddedLength; offset += 64) {
            compress(state, message, offset);
        }
        for (int i = 0; i < 8; i++) {
            int word = state[i];
            bytes[i * 4] = (byte) (word >>> 24);
            bytes[i * 4 + 1] = (byte) (word >>> 16);
            bytes[i * 4 + 2] = (byte) (word >>> 8);
            bytes[i * 4 + 3] = (byte) word;
        }
    }
}
