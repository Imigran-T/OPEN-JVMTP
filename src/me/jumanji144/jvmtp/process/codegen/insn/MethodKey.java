package me.jumanji144.jvmtp.process.codegen.insn;

import java.util.Objects;

public final class MethodKey {
    private final String owner;
    private final String name;
    private final String desc;

    private MethodKey(String ownerName, String methodName, String descriptor) {
        this.owner = ownerName;
        this.name = methodName;
        this.desc = descriptor;
    }

    @Override
    public final String toString() {
        return "MethodKey{owner='" + owner + '\'' + ", name='" + name + '\'' + ", desc='" + desc + '\'' + '}';
    }

    @Override
    public final int hashCode() {
        return Objects.hash(owner, name, desc);
    }

    @Override
    public final boolean equals(Object value) {
        if (this == value) {
            return true;
        }
        if (!(value instanceof MethodKey)) {
            return false;
        }
        MethodKey other = (MethodKey) value;
        return Objects.equals(owner, other.owner)
                && Objects.equals(name, other.name)
                && Objects.equals(desc, other.desc);
    }

    public String owner() {
        return owner;
    }

    public String name() {
        return name;
    }

    public String desc() {
        return desc;
    }
}
