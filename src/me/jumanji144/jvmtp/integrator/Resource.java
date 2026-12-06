package me.jumanji144.jvmtp.integrator;

import java.util.Arrays;
import java.util.Objects;

public final class Resource {
    private final String name;
    private final byte[] data;

    public Resource(String name, byte[] bytes) {
        this.name = name;
        this.data = bytes;
    }

    @Override
    public final String toString() {
        return "Resource[name=" + this.name + ", data=" + Arrays.toString(this.data) + "]";
    }

    @Override
    public final int hashCode() {
        int hash = 17;
        hash = 31 * hash + Objects.hashCode(this.name);
        hash = 31 * hash + Arrays.hashCode(this.data);
        return hash;
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Resource)) {
            return false;
        }
        Resource that = (Resource) other;
        return Arrays.equals(this.data, that.data) && Objects.equals(this.name, that.name);
    }

    public String name() {
        return this.name;
    }

    public byte[] data() {
        return this.data;
    }
}
