package me.jumanji144.jvmtp.util;

public final class ChaCha20 {

    private ChaCha20() {
    }

    private static int rotl(int index, int index2) {
        return index << index2 | index >>> (32 - index2);
    }

    private static void quarterRound(int[] values, int index, int index2, int index3, int index4) {
        values[index] += values[index2];
        values[index4] = rotl(values[index4] ^ values[index], 16);
        values[index3] += values[index4];
        values[index2] = rotl(values[index2] ^ values[index3], 12);
        values[index] += values[index2];
        values[index4] = rotl(values[index4] ^ values[index], 8);
        values[index3] += values[index4];
        values[index2] = rotl(values[index2] ^ values[index3], 7);
    }

    private static int leWord(byte[] bytes, int index) {
        return (bytes[index] & 0xff)
                | ((bytes[index + 1] & 0xff) << 8)
                | ((bytes[index + 2] & 0xff) << 16)
                | ((bytes[index + 3] & 0xff) << 24);
    }

    private static void block(int[] values, int[] values2, int index, byte[] bytes) {
        int[] state = new int[16];
        state[0] = 0x61707865;
        state[1] = 0x3320646e;
        state[2] = 0x79622d32;
        state[3] = 0x6b206574;
        for (int i = 0; i < 8; i++) {
            state[4 + i] = values[i];
        }
        state[12] = index;
        state[13] = leWord(bytes, 0);
        state[14] = leWord(bytes, 4);
        state[15] = leWord(bytes, 8);
        int[] working = new int[16];
        System.arraycopy(state, 0, working, 0, 16);
        for (int round = 0; round < 10; round++) {
            quarterRound(working, 0, 4, 8, 12);
            quarterRound(working, 1, 5, 9, 13);
            quarterRound(working, 2, 6, 10, 14);
            quarterRound(working, 3, 7, 11, 15);
            quarterRound(working, 0, 5, 10, 15);
            quarterRound(working, 1, 6, 11, 12);
            quarterRound(working, 2, 7, 8, 13);
            quarterRound(working, 3, 4, 9, 14);
        }
        for (int i = 0; i < 16; i++) {
            values2[i] = working[i] + state[i];
        }
    }

    public static byte[] crypt(byte[] bytes, byte[] bytes2, byte[] bytes3) {
        int[] key = new int[8];
        for (int i = 0; i < 8; i++) {
            key[i] = leWord(bytes, i * 4);
        }
        byte[] nonce = new byte[12];
        int nonceLength = Math.min(12, bytes2.length);
        System.arraycopy(bytes2, 0, nonce, 0, nonceLength);
        byte[] output = new byte[bytes3.length];
        int[] block = new int[16];
        byte[] stream = new byte[64];
        int counter = 0;
        for (int position = 0; position < bytes3.length; position += 64) {
            block(key, block, counter++, nonce);
            for (int i = 0; i < 16; i++) {
                int word = block[i];
                stream[i * 4] = (byte) word;
                stream[i * 4 + 1] = (byte) (word >>> 8);
                stream[i * 4 + 2] = (byte) (word >>> 16);
                stream[i * 4 + 3] = (byte) (word >>> 24);
            }
            int count = Math.min(64, bytes3.length - position);
            for (int i = 0; i < count; i++) {
                output[position + i] = (byte) (bytes3[position + i] ^ stream[i]);
            }
        }
        return output;
    }

    public static void emitDecrypt(StringBuilder output, int index) {
        emitDecrypt(output, index, false);
    }

    public static void emitDecrypt(StringBuilder output, int index, boolean flag) {
        String keyName = flag ? "decryptionKey" : "derivedKey";
        String nonceName = flag ? "decryptionNonce" : "derivedNonce";
        output.append("private static byte[] decrypt(byte[] payload) {\n");
        output.append("    int[] keyWords = new int[8];\n");
        output.append("    for (int i = 0; i < 8; i++) {\n");
        output.append("        keyWords[i] = (" + keyName + "[i * 4] & 0xff)\n");
        output.append("                | ((" + keyName + "[i * 4 + 1] & 0xff) << 8)\n");
        output.append("                | ((" + keyName + "[i * 4 + 2] & 0xff) << 16)\n");
        output.append("                | ((" + keyName + "[i * 4 + 3] & 0xff) << 24);\n");
        output.append("    }\n");
        output.append("    byte[] result = new byte[payload.length];\n");
        output.append("    int counter = " + (index & 0x7fffffff) + ";\n");
        output.append("    for (int position = 0; position < payload.length; position += 64) {\n");
        output.append("        int[] streamWords = new int[16];\n");
        output.append("        chachaBlock(keyWords, streamWords, counter++, " + nonceName + ");\n");
        output.append("        for (int i = 0; i < 16 && position + i * 4 < payload.length; i++) {\n");
        output.append("            int word = streamWords[i];\n");
        output.append("            int offset = position + i * 4;\n");
        output.append("            result[offset] = (byte) (payload[offset] ^ word);\n");
        output.append("            if (offset + 1 < payload.length) result[offset + 1] = (byte) (payload[offset + 1] ^ (word >>> 8));\n");
        output.append("            if (offset + 2 < payload.length) result[offset + 2] = (byte) (payload[offset + 2] ^ (word >>> 16));\n");
        output.append("            if (offset + 3 < payload.length) result[offset + 3] = (byte) (payload[offset + 3] ^ (word >>> 24));\n");
        output.append("        }\n");
        output.append("    }\n");
        output.append("    return result;\n");
        output.append("}\n");
    }
}
