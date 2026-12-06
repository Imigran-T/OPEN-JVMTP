package me.jumanji144.jvmtp.generated;

public final class GeneratedClass21 {
    private GeneratedClass21() {
    }

    public static String generate(String text, String text2) {
        if (text == null && text2 == null) {
            return "";
        }
        if (text == null || text.isEmpty()) {
            return text2 == null ? "" : text2;
        }
        if (text2 == null || text2.isEmpty()) {
            return text;
        }
        long state = 0x811C9DC5L;
        String combined = text + text2;
        for (int i = 0; i < combined.length(); i++) {
            state ^= combined.charAt(i);
            state *= 16777619L;
            state ^= state >>> 13;
        }
        state ^= state >>> 16;
        state *= 0x7FEB352DL;
        state ^= state >>> 15;
        state *= 0x846CA68BL;
        state ^= state >>> 16;
        return Long.toUnsignedString(state, 36);
    }

    public static String xorKeystream(String text, int index) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        long state = Integer.toUnsignedLong(index) ^ 0x9E3779B97F4A7C15L;
        char[] result = new char[text.length()];
        for (int i = 0; i < result.length; i++) {
            state ^= state >>> 12;
            state ^= state << 25;
            state ^= state >>> 27;
            result[i] = (char) (text.charAt(i) ^ (char) (state & 0xFFFFL));
        }
        return new String(result);
    }
}
