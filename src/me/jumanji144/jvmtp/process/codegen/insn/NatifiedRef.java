package me.jumanji144.jvmtp.process.codegen.insn;

import java.util.Objects;

public final class NatifiedRef {
    private final String owner;
    private final String name;
    private final String desc;
    private final boolean isStatic;

    public NatifiedRef(String ownerName, String methodName, String descriptor, boolean flag) {
        this.owner = ownerName;
        this.name = methodName;
        this.desc = descriptor;
        this.isStatic = flag;
    }

    @Override
    public final String toString() {
        StringBuilder result = new StringBuilder();
        result.append(owner).append('.').append(name).append(desc);
        if (isStatic) {
            result.append(" static");
        }
        return result.toString();
    }

    @Override
    public final int hashCode() {
        int hash = 17;
        hash = 31 * hash + Objects.hashCode(owner);
        hash = 31 * hash + Objects.hashCode(name);
        hash = 31 * hash + Objects.hashCode(desc);
        hash = 31 * hash + Boolean.hashCode(isStatic);
        return hash;
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof NatifiedRef)) {
            return false;
        }
        NatifiedRef that = (NatifiedRef) other;
        return isStatic == that.isStatic
                && Objects.equals(owner, that.owner)
                && Objects.equals(name, that.name)
                && Objects.equals(desc, that.desc);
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

    public boolean isStatic() {
        return isStatic;
    }
}
