package me.jumanji144.jvmtp.compile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class NativePacker {
    private static final long MANIFEST_MAGIC = 5356553831322831665L;
    private static final int MANIFEST_SIZE = 24;
    private static final String ELF_CODE = ".text";
    private static final String ELF_MANIFEST = "jvmtpmf";
    private static final String PE_CODE = ".text";
    private static final String PE_MANIFEST = ".jvmtpmf";
    private static final String MACHO_CODE = "__text";
    private static final String MACHO_MANIFEST = "__jvmtpmf";

    private NativePacker() {
    }

    public static boolean pack(Path jarPath, int[] values) throws IOException {
        byte[] jar = Files.readAllBytes(jarPath);
        byte[] manifest = new byte[MANIFEST_SIZE];
        writeI64(manifest, 0, MANIFEST_MAGIC);
        writeI64(manifest, 8, jar.length);
        writeI64(manifest, 16, values.length);
        byte[] code = new byte[jar.length];
        System.arraycopy(jar, 0, code, 0, jar.length);
        streamXor(code, 0, values.length, values);
        byte[] image = new byte[manifest.length + code.length];
        System.arraycopy(manifest, 0, image, 0, manifest.length);
        System.arraycopy(code, 0, image, manifest.length, code.length);
        Path target = jarPath.resolveSibling(jarPath.getFileName().toString() + ".packed");
        Files.write(target, image);
        return true;
    }

    private static void streamXor(byte[] bytes, int index, int index2, int[] values) {
        if (bytes == null || values == null || values.length < 4) {
            return;
        }
        int k0 = values[0];
        int k1 = values[1];
        int k2 = values[2];
        int k3 = values[3];
        int count = Math.max(0, Math.min(index2, bytes.length - index));
        for (int i = 0; i < count; i++) {
            int s = k0 ^ (k1 * (i + 1));
            s *= (k2 | 1);
            s ^= (s >>> 16);
            s += k3;
            bytes[index + i] = (byte) (bytes[index + i] ^ (byte) s);
        }
    }

    private static Section find(List<Section> items, String name) {
        if (items == null || name == null) {
            return null;
        }
        for (Section item : items) {
            if (item != null && name.equals(item.name())) {
                return item;
            }
        }
        return null;
    }

    private static boolean isElf(byte[] bytes) {
        return bytes != null && bytes.length >= 4
                && (bytes[0] & 0xFF) == 0x7F
                && bytes[1] == 'E' && bytes[2] == 'L' && bytes[3] == 'F';
    }

    private static List<Section> parseElf(byte[] bytes) {
        List<Section> sections = new ArrayList<Section>();
        if (!isElf(bytes) || bytes.length < 64) {
            return sections;
        }
        long sectionTableOffset = readU64(bytes, 0x28);
        int entrySize = readU16(bytes, 0x3A);
        int sectionCount = readU16(bytes, 0x3C);
        int nameTableIndex = readU16(bytes, 0x3E);
        if (entrySize < 64 || sectionCount <= 0 || nameTableIndex >= sectionCount) {
            return sections;
        }
        long stringTableOffset = readU64(bytes, (int) (sectionTableOffset + (long) nameTableIndex * entrySize + 0x18));
        if (stringTableOffset < 0 || stringTableOffset >= bytes.length) {
            return sections;
        }
        for (int i = 0; i < sectionCount; i++) {
            int base = (int) (sectionTableOffset + (long) i * entrySize);
            if (base < 0 || base + 64 > bytes.length) {
                break;
            }
            int nameOffset = readU32(bytes, base);
            long offset = readU64(bytes, base + 0x18);
            long address = readU64(bytes, base + 0x10);
            long size = readU64(bytes, base + 0x20);
            String name = readCString(bytes, (int) (stringTableOffset + nameOffset));
            sections.add(new Section(name, offset, address, size));
        }
        return sections;
    }

    private static boolean isPe(byte[] bytes) {
        if (bytes == null || bytes.length < 0x40 || bytes[0] != 'M' || bytes[1] != 'Z') {
            return false;
        }
        int peOffset = readU32(bytes, 0x3C);
        return peOffset >= 0 && peOffset + 4 <= bytes.length
                && bytes[peOffset] == 'P' && bytes[peOffset + 1] == 'E'
                && bytes[peOffset + 2] == 0 && bytes[peOffset + 3] == 0;
    }

    private static List<Section> parsePe(byte[] bytes) {
        List<Section> sections = new ArrayList<Section>();
        if (!isPe(bytes)) {
            return sections;
        }
        int peOffset = readU32(bytes, 0x3C);
        int sectionCount = readU16(bytes, peOffset + 6);
        int optionalHeaderSize = readU16(bytes, peOffset + 20);
        int tableOffset = peOffset + 24 + optionalHeaderSize;
        for (int i = 0; i < sectionCount; i++) {
            int base = tableOffset + i * 40;
            if (base < 0 || base + 40 > bytes.length) {
                break;
            }
            String name = readCString(bytes, base, 8);
            int virtualSize = readU32(bytes, base + 8);
            long virtualAddress = Integer.toUnsignedLong(readU32(bytes, base + 12));
            int rawSize = readU32(bytes, base + 16);
            long rawOffset = Integer.toUnsignedLong(readU32(bytes, base + 20));
            long size = rawSize != 0 ? rawSize : virtualSize;
            sections.add(new Section(name, rawOffset, virtualAddress, size));
        }
        return sections;
    }

    private static boolean isMachO64(byte[] bytes) {
        return bytes != null && bytes.length >= 4
                && (bytes[0] & 0xFF) == 0xCF
                && (bytes[1] & 0xFF) == 0xFA
                && (bytes[2] & 0xFF) == 0xED
                && (bytes[3] & 0xFF) == 0xFE;
    }

    private static List<Section> parseMachO64(byte[] bytes) {
        List<Section> sections = new ArrayList<Section>();
        if (!isMachO64(bytes) || bytes.length < 32) {
            return sections;
        }
        int commandCount = readU32(bytes, 16);
        int offset = 32;
        for (int command = 0; command < commandCount; command++) {
            if (offset + 8 > bytes.length) {
                break;
            }
            int kind = readU32(bytes, offset);
            int size = readU32(bytes, offset + 4);
            if (size < 8 || offset + size > bytes.length) {
                break;
            }
            if (kind == 0x19 && size >= 72) {
                long fileOffset = readU64(bytes, offset + 0x28);
                int sectionCount = readU32(bytes, offset + 0x38);
                int sectionBase = offset + 72;
                for (int i = 0; i < sectionCount; i++) {
                    int sectionOffset = sectionBase + i * 80;
                    if (sectionOffset < 0 || sectionOffset + 80 > offset + size) {
                        break;
                    }
                    String name = readCString(bytes, sectionOffset, 16);
                    long address = readU64(bytes, sectionOffset + 0x20);
                    long sectionSize = readU64(bytes, sectionOffset + 0x28);
                    long sectionFileOffset = Integer.toUnsignedLong(readU32(bytes, sectionOffset + 0x30));
                    sections.add(new Section(name, fileOffset + sectionFileOffset, address, sectionSize));
                }
            }
            offset += size;
        }
        return sections;
    }

    private static int readU16(byte[] bytes, int index) {
        return (bytes[index] & 0xFF) | ((bytes[index + 1] & 0xFF) << 8);
    }

    private static int readU32(byte[] bytes, int index) {
        return (bytes[index] & 0xFF)
                | ((bytes[index + 1] & 0xFF) << 8)
                | ((bytes[index + 2] & 0xFF) << 16)
                | ((bytes[index + 3] & 0xFF) << 24);
    }

    private static long readU64(byte[] bytes, int index) {
        long result = 0L;
        for (int i = 7; i >= 0; i--) {
            result = (result << 8) | (bytes[index + i] & 0xFFL);
        }
        return result;
    }

    private static void writeU32(byte[] bytes, int index, int value) {
        bytes[index] = (byte) value;
        bytes[index + 1] = (byte) (value >>> 8);
        bytes[index + 2] = (byte) (value >>> 16);
        bytes[index + 3] = (byte) (value >>> 24);
    }

    private static void writeI64(byte[] bytes, int index, long value) {
        for (int i = 0; i < 8; i++) {
            bytes[index + i] = (byte) (value >>> (i * 8));
        }
    }

    private static String readCString(byte[] bytes, int index) {
        int end = index;
        while (end < bytes.length && bytes[end] != 0) {
            end++;
        }
        return new String(bytes, index, end - index, StandardCharsets.ISO_8859_1);
    }

    private static String readCString(byte[] bytes, int index, int index2) {
        int limit = Math.min(index + index2, bytes.length);
        int end = index;
        while (end < limit && bytes[end] != 0) {
            end++;
        }
        return new String(bytes, index, end - index, StandardCharsets.ISO_8859_1);
    }

    private static final class Section {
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
        public String toString() {
            return "Section[name=" + this.name + ", fileOffset=" + this.fileOffset
                    + ", vaddr=" + this.vaddr + ", size=" + this.size + "]";
        }

        @Override
        public int hashCode() {
            int result = 1;
            result = 31 * result + Objects.hashCode(this.name);
            result = 31 * result + Long.hashCode(this.fileOffset);
            result = 31 * result + Long.hashCode(this.vaddr);
            result = 31 * result + Long.hashCode(this.size);
            return result;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Section)) {
                return false;
            }
            Section that = (Section) other;
            return this.fileOffset == that.fileOffset
                    && this.vaddr == that.vaddr
                    && this.size == that.size
                    && Objects.equals(this.name, that.name);
        }

        public String name() {
            return this.name;
        }

        public long fileOffset() {
            return this.fileOffset;
        }

        public long vaddr() {
            return this.vaddr;
        }

        public long size() {
            return this.size;
        }
    }
}
