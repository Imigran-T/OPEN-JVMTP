package me.jumanji144.jvmtp.compile;

import java.util.Objects;

public final class Section {
    private final String name;
    private final long fileOffset;
    private final long vaddr;
    private final long size;

    private Section(String sectionName, long l, long l2, long l3) {
        this.name = sectionName;
        this.fileOffset = l;
        this.vaddr = l2;
        this.size = l3;
    }

    @Override
    public final String toString() {
        return "Section{name='" + name + '\'' + ", fileOffset=" + fileOffset
                + ", vaddr=" + vaddr + ", size=" + size + '}';
    }

    @Override
    public final int hashCode() {
        return Objects.hash(name, fileOffset, vaddr, size);
    }

    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Section)) {
            return false;
        }
        Section section = (Section) other;
        return fileOffset == section.fileOffset
                && vaddr == section.vaddr
                && size == section.size
                && Objects.equals(name, section.name);
    }

    public String name() {
        return name;
    }

    public long fileOffset() {
        return fileOffset;
    }

    public long vaddr() {
        return vaddr;
    }

    public long size() {
        return size;
    }
}
