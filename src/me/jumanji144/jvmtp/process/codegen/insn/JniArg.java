package me.jumanji144.jvmtp.process.codegen.insn;

import java.util.Objects;

final class JniArg {
    private final char suffix;
    private final String value;

    private JniArg(char suffix, String value) {
        this.suffix = suffix;
        this.value = value;
    }

    @Override
    public String toString() {
        return "JniArg[suffix=" + this.suffix + ", value=" + this.value + "]";
    }

    @Override
    public int hashCode() {
        return 31 * (31 + Character.hashCode(this.suffix)) + Objects.hashCode(this.value);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof JniArg)) {
            return false;
        }
        JniArg that = (JniArg) other;
        return this.suffix == that.suffix && Objects.equals(this.value, that.value);
    }

    public char suffix() {
        return this.suffix;
    }

    public String value() {
        return this.value;
    }

    public String jniSuffix() {
        return this.value;
    }
}
