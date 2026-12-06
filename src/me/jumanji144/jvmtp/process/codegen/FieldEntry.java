package me.jumanji144.jvmtp.process.codegen;

import java.util.Objects;

public final class FieldEntry {
    private final String owner;
    private final String name;
    private final String desc;
    private final boolean isStatic;

    public FieldEntry(String ownerName, String fieldName, String descriptor, boolean flag) {
        this.owner = ownerName;
        this.name = fieldName;
        this.desc = descriptor;
        this.isStatic = flag;
    }

    @Override
    public final String toString() {
        return "FieldEntry[owner=" + this.owner + ", name=" + this.name
                + ", desc=" + this.desc + ", isStatic=" + this.isStatic + "]";
    }

    @Override
    public final int hashCode() {
        return Objects.hash(this.owner, this.name, this.desc, this.isStatic);
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof FieldEntry)) {
            return false;
        }
        FieldEntry that = (FieldEntry) other;
        return this.isStatic == that.isStatic
                && Objects.equals(this.owner, that.owner)
                && Objects.equals(this.name, that.name)
                && Objects.equals(this.desc, that.desc);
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
