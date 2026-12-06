package me.jumanji144.jvmtp.process.codegen;

import java.util.Objects;

public final class MethodEntry {
    private final String owner;
    private final String name;
    private final String desc;
    private final boolean isStatic;

    public MethodEntry(String ownerName, String methodName, String descriptor, boolean flag) {
        this.owner = ownerName;
        this.name = methodName;
        this.desc = descriptor;
        this.isStatic = flag;
    }

    @Override
    public final String toString() {
        return "MethodEntry[owner=" + this.owner + ", name=" + this.name
                + ", desc=" + this.desc + ", isStatic=" + this.isStatic + "]";
    }

    @Override
    public final int hashCode() {
        return Objects.hash(this.owner, this.name, this.desc, this.isStatic);
    }

    @Override
    public final boolean equals(Object value) {
        if (this == value) {
            return true;
        }
        if (!(value instanceof MethodEntry)) {
            return false;
        }
        MethodEntry other = (MethodEntry) value;
        return this.isStatic == other.isStatic
                && Objects.equals(this.owner, other.owner)
                && Objects.equals(this.name, other.name)
                && Objects.equals(this.desc, other.desc);
    }

    public String owner() {
        return this.owner;
    }

    public String name() {
        return this.name;
    }

    public String desc() {
        return this.desc;
    }

    public boolean isStatic() {
        return this.isStatic;
    }
}
