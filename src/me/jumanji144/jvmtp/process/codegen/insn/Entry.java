package me.jumanji144.jvmtp.process.codegen.insn;

import java.util.Objects;

public final class Entry {
    private final String owner;
    private final String name;
    private final String desc;
    private final Intrinsics.Intrinsic intrinsic;

    public Entry(String ownerName, String methodName, String descriptor, Intrinsics.Intrinsic intrinsic) {
        this.owner = ownerName;
        this.name = methodName;
        this.desc = descriptor;
        this.intrinsic = intrinsic;
    }

    @Override
    public final String toString() {
        return "Entry{owner='" + owner + '\'' + ", name='" + name + '\'' + ", desc='" + desc + '\'' + ", intrinsic=" + intrinsic + '}';
    }

    @Override
    public final int hashCode() {
        return Objects.hash(owner, name, desc, intrinsic);
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Entry)) {
            return false;
        }
        Entry that = (Entry) other;
        return Objects.equals(owner, that.owner)
                && Objects.equals(name, that.name)
                && Objects.equals(desc, that.desc)
                && intrinsic == that.intrinsic;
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

    public Intrinsics.Intrinsic intrinsic() {
        return intrinsic;
    }
}
