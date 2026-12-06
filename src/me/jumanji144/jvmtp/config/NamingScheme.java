package me.jumanji144.jvmtp.config;

import java.util.Locale;
import java.util.Objects;

public enum NamingScheme {
    FIXED,
    HASH,
    ALPHABETIC,
    RANDOM;

    public String generate(String input, String hint) {
        if (hint == null || hint.isEmpty()) {
            return generateValue(this, "", input, 0);
        }
        return parse(hint).generate(input);
    }

    public static Parsed parse(String input) {
        if (input == null || input.isEmpty()) {
            return new Parsed(FIXED, "");
        }
        String spec = input.trim();
        int separator = spec.indexOf(':');
        if (separator < 0) {
            return new Parsed(FIXED, spec);
        }
        String name = spec.substring(0, separator).trim().toUpperCase(Locale.ROOT);
        String param = spec.substring(separator + 1).trim();
        NamingScheme scheme;
        if (name.equals("HASH")) {
            scheme = HASH;
        } else if (name.equals("ALPHABETIC")) {
            scheme = ALPHABETIC;
        } else if (name.equals("RANDOM")) {
            scheme = RANDOM;
        } else {
            scheme = FIXED;
        }
        return new Parsed(scheme, param);
    }

    private static void initNative() {
    }

    private static String generateValue(NamingScheme scheme, String param, String input, int index) {
        switch (scheme) {
            case FIXED:
                return param;
            case HASH:
                return hashName(param, input, index);
            case ALPHABETIC:
                return alphabeticName(index);
            case RANDOM:
            default:
                return randomName(param, input, index);
        }
    }

    private static String hashName(String param, String input, int index) {
        long hash = 0x811C9DC5L;
        String source = param + '\u0000' + input + '\u0000' + index;
        for (int i = 0; i < source.length(); i++) {
            hash ^= source.charAt(i);
            hash *= 0x01000193L;
        }
        int length = param.isEmpty() ? 8 : parseLength(param, 8);
        String text = Long.toUnsignedString(hash, 36);
        if (text.length() >= length) {
            return text.substring(0, length);
        }
        StringBuilder result = new StringBuilder(length);
        result.append(text);
        while (result.length() < length) {
            result.append('0');
        }
        return result.toString();
    }

    private static int parseLength(String param, int fallback) {
        try {
            int value = Integer.parseInt(param.trim());
            return value > 0 ? value : fallback;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String alphabeticName(int index) {
        int value = Math.max(0, index);
        StringBuilder result = new StringBuilder();
        do {
            result.insert(0, (char) ('a' + value % 26));
            value /= 26;
        } while (value > 0 && result.length() < 8);
        return result.toString();
    }

    private static String randomName(String param, String input, int index) {
        int length = parseLength(param, 8);
        long state = 0x9E3779B97F4A7C15L;
        String seed = input + '\u0000' + index + '\u0000' + param;
        for (int i = 0; i < seed.length(); i++) {
            state ^= seed.charAt(i);
            state *= 0x5851F42D4C957F2DL;
        }
        StringBuilder result = new StringBuilder(length);
        String alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        for (int i = 0; i < length; i++) {
            state = state * 0x5851F42D4C957F2DL + 0x14057B7EF767814FL;
            int digit = (int) ((state >>> 33) % alphabet.length());
            result.append(alphabet.charAt(digit));
        }
        return result.toString();
    }

    public static final class Parsed {
        private final NamingScheme scheme;
        private final String param;

        public Parsed(NamingScheme namingScheme, String spec) {
            this.scheme = namingScheme;
            this.param = spec;
        }

        public String generate(String input) {
            return generateValue(scheme, param, input, 0);
        }

        public String generate(String input, int index) {
            return generateValue(scheme, param, input, index);
        }

        @Override
        public final String toString() {
            return "Parsed[scheme=" + scheme + ", param=" + param + "]";
        }

        @Override
        public final int hashCode() {
            return Objects.hash(scheme, param);
        }

        @Override
        public final boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Parsed)) {
                return false;
            }
            Parsed that = (Parsed) other;
            return scheme == that.scheme && Objects.equals(param, that.param);
        }

        public NamingScheme scheme() {
            return scheme;
        }

        public String param() {
            return param;
        }
    }
}
