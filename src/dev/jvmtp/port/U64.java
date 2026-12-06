package dev.jvmtp.port;

public final class U64 {
    public static final long MAX_UNSIGNED = -1L;

    private U64() {
    }

    public static long divideUnsigned(long dividend, long divisor) {
        return Long.divideUnsigned(dividend, divisor);
    }

    public static long remainderUnsigned(long dividend, long divisor) {
        return Long.remainderUnsigned(dividend, divisor);
    }

    public static int compareUnsigned(long left, long right) {
        return Long.compareUnsigned(left, right);
    }

    public static String toUnsignedString(long value, int radix) {
        return Long.toUnsignedString(value, radix);
    }

    public static String toUnsignedString(long value) {
        return Long.toUnsignedString(value);
    }

    public static String toUnsignedHex(long value) {
        return Long.toHexString(value);
    }

    public static long parseUnsignedLong(String text) {
        return parseUnsignedLong(text, 10);
    }

    public static long parseUnsignedLong(String text, int radix) {
        if (text == null) {
            throw new NumberFormatException("null");
        }
        if (radix < Character.MIN_RADIX || radix > Character.MAX_RADIX) {
            throw new NumberFormatException("radix " + radix);
        }
        int length = text.length();
        int index = 0;
        while (index < length && text.charAt(index) <= ' ') {
            index++;
        }
        boolean negative = false;
        if (index < length) {
            char sign = text.charAt(index);
            if (sign == '+') {
                index++;
            } else if (sign == '-') {
                negative = true;
                index++;
            }
        }
        if (radix == 16 && index + 1 < length && text.charAt(index) == '0') {
            char marker = text.charAt(index + 1);
            if (marker == 'x' || marker == 'X') {
                index += 2;
            }
        }
        if (index >= length) {
            throw new NumberFormatException(text);
        }
        long value = 0L;
        boolean saturated = false;
        for (; index < length; index++) {
            int digit = Character.digit(text.charAt(index), radix);
            if (digit < 0) {
                throw new NumberFormatException(text);
            }
            if (!saturated) {
                long ceiling = Long.divideUnsigned(MAX_UNSIGNED - (long) digit, (long) radix);
                if (Long.compareUnsigned(value, ceiling) > 0) {
                    saturated = true;
                } else {
                    value = value * (long) radix + (long) digit;
                }
            }
        }
        if (saturated) {
            return MAX_UNSIGNED;
        }
        return negative ? -value : value;
    }

    public static long shiftRightUnsigned(long value, int distance) {
        return value >>> distance;
    }

    public static int shiftRightUnsignedInt(int value, int distance) {
        return value >>> distance;
    }

    public static long rotateLeft(long value, int distance) {
        return Long.rotateLeft(value, distance);
    }

    public static long rotateRight(long value, int distance) {
        return Long.rotateRight(value, distance);
    }

    public static int rotateLeftInt(int value, int distance) {
        return Integer.rotateLeft(value, distance);
    }

    public static int rotateRightInt(int value, int distance) {
        return Integer.rotateRight(value, distance);
    }

    public static long addBitIdentical(long left, long right) {
        return left + right;
    }

    public static long multiplyBitIdentical(long left, long right) {
        return left * right;
    }

    public static int addBitIdenticalInt(int left, int right) {
        return left + right;
    }

    public static int multiplyBitIdenticalInt(int left, int right) {
        return left * right;
    }

    public static int castU8(long value) {
        return (int) (value & 0xFFL);
    }

    public static int castI8(long value) {
        return (int) (byte) (value & 0xFFL);
    }

    public static int castU16(long value) {
        return (int) (value & 0xFFFFL);
    }

    public static int castI16(long value) {
        return (int) (short) (value & 0xFFFFL);
    }

    public static char castChar16(long value) {
        return (char) (value & 0xFFFFL);
    }

    public static int castU32(long value) {
        return (int) (value & 0xFFFFFFFFL);
    }

    public static long castI32(long value) {
        return (long) (int) (value & 0xFFFFFFFFL);
    }

    public static int byteAt(long value, int position) {
        return (int) ((value >>> ((position & 7) * 8)) & 0xFFL);
    }

    public static int wordAt(long value, int position) {
        return (int) ((value >>> ((position & 3) * 16)) & 0xFFFFL);
    }

    public static int dwordAt(long value, int position) {
        return (int) (value >>> ((position & 1) * 32));
    }

    public static int divideUnsignedInt(int dividend, int divisor) {
        return Integer.divideUnsigned(dividend, divisor);
    }

    public static int remainderUnsignedInt(int dividend, int divisor) {
        return Integer.remainderUnsigned(dividend, divisor);
    }

    public static int compareUnsignedInt(int left, int right) {
        return Integer.compareUnsigned(left, right);
    }

    public static String toUnsignedStringInt(int value, int radix) {
        return Integer.toUnsignedString(value, radix);
    }

    public static String toUnsignedHexInt(int value) {
        return Integer.toHexString(value);
    }

    public static int parseUnsignedInt(String text) {
        return parseUnsignedInt(text, 10);
    }

    public static int parseUnsignedInt(String text, int radix) {
        long parsed = parseUnsignedLong(text, radix);
        if (Long.compareUnsigned(parsed, 0xFFFFFFFFL) > 0) {
            return -1;
        }
        return (int) parsed;
    }
}
