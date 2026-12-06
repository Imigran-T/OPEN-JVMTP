package me.jumanji144.jvmtp.runtime;

import java.util.concurrent.ConcurrentHashMap;
import java.security.NoSuchAlgorithmException;
import java.security.MessageDigest;
import java.util.HashMap;
import java.io.DataInputStream;
import java.util.Arrays;
import java.util.Iterator;
import java.util.ArrayList;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.util.zip.InflaterInputStream;
import java.util.zip.Inflater;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

public final class ResourceStore
{
    private static int SALT_LEN = 8;
    private static byte[] PEPPER;
    public static final String POINTER = "META-INF/jvmtp-rb";
    private static Map<String, byte[]> BLOB_CACHE;
    private static Map<String, Map<String, long[]>> DIR_CACHE;

    


    private ResourceStore() {
    }

    


    public static InputStream open(final Class<?> clazz, final String blobName, final String resourceName) throws IOException {
        ensureLoaded(clazz, blobName);
        final long[] values = (long[])ResourceStore.DIR_CACHE.get(blobName).get(resourceName);
        if (values == null) {
            throw new IOException("resource not found in blob: " + resourceName);
        }
        return new InflaterInputStream(new ByteArrayInputStream(ResourceStore.BLOB_CACHE.get(blobName), (int)values[0], (int)values[1]), new Inflater(true));
    }

    


    public static String blobPointer(final Class<?> clazz) {
        try (final InputStream resourceAsStream = clazz.getResourceAsStream("/META-INF/jvmtp-rb")) {
            if (resourceAsStream == null) {
                final String pointer = null;
                if (resourceAsStream != null) {
                    resourceAsStream.close();
                }
                return pointer;
            }
            final String trim = new String(resourceAsStream.readAllBytes(), StandardCharsets.UTF_8).trim();
            return trim.isEmpty() ? null : trim;
        }
        catch (final IOException ex) {
            return null;
        }
    }

    


    public static InputStream openResource(final Class<?> clazz, final String resourceName) throws IOException {
        final InputStream resourceAsStream = clazz.getResourceAsStream(resourceName.startsWith("/") ? resourceName : ("/" + resourceName));
        if (resourceAsStream != null) {
            return resourceAsStream;
        }
        final String blobPointer = blobPointer(clazz);
        if (blobPointer == null) {
            return null;
        }
        return open(clazz, blobPointer, resourceName.startsWith("/") ? resourceName.substring(1) : resourceName);
    }

    


    public static List<String> list(final Class<?> clazz, final String blobName, final String prefix) throws IOException {
        ensureLoaded(clazz, blobName);
        final ArrayList items = new ArrayList();
        for (final String s2 : ResourceStore.DIR_CACHE.get(blobName).keySet()) {
            if (s2.startsWith(prefix)) {
                items.add(s2);
            }
        }
        return items;
    }

    


    private static void ensureLoaded(final Class<?> clazz, final String blobName) throws IOException {
        if (ResourceStore.DIR_CACHE.containsKey(blobName)) {
            return;
        }
        final String name = blobName.startsWith("/") ? blobName : "/" + blobName;
        byte[] raw;
        try (final InputStream resourceAsStream = clazz.getResourceAsStream(name)) {
            if (resourceAsStream == null) {
                throw new IOException("resource blob not found: " + name);
            }
            raw = resourceAsStream.readAllBytes();
        }
        if (raw.length < 12) {
            throw new IOException("resource blob truncated");
        }
        final byte[] blob = raw.clone();
        final byte[] key = deriveKey(Arrays.copyOfRange(blob, 0, 8));
        xorKeystream(blob, 8, blob.length - 8, key);
        final ByteArrayInputStream in = new ByteArrayInputStream(blob, 8, blob.length - 8);
        final DataInputStream data = new DataInputStream(in);
        final byte[] tag = new byte[4];
        data.readFully(tag);
        if (!Arrays.equals(tag, checkTag(key))) {
            throw new IOException("bad resource blob");
        }
        data.readUnsignedByte();
        final int entryCount = data.readUnsignedShort();
        skipPad(data);
        final String[] names = new String[entryCount];
        final int[] lengths = new int[entryCount];
        for (int entryIndex = 0; entryIndex < entryCount; ++entryIndex) {
            final byte[] nameBytes = new byte[data.readUnsignedShort()];
            data.readFully(nameBytes);
            names[entryIndex] = new String(nameBytes, StandardCharsets.UTF_8);
            data.readInt();
            lengths[entryIndex] = data.readInt();
            skipPad(data);
        }
        final int dataStart = blob.length - in.available();
        final Map<String, long[]> entries = new HashMap<>(entryCount * 2);
        int offset = dataStart;
        for (int entryIndex = 0; entryIndex < entryCount; ++entryIndex) {
            entries.put(names[entryIndex], new long[] { offset, lengths[entryIndex] });
            offset += lengths[entryIndex];
        }
        ResourceStore.BLOB_CACHE.putIfAbsent(name, blob);
        ResourceStore.DIR_CACHE.putIfAbsent(name, entries);
    }

    


    private static void skipPad(final DataInputStream dataInputStream) throws IOException {
        dataInputStream.readFully(new byte[dataInputStream.readUnsignedByte()]);
    }

    


    private static byte[] deriveKey(final byte[] salt) {
        final byte[] bytes = new byte[ResourceStore.PEPPER.length + salt.length];
        System.arraycopy(ResourceStore.PEPPER, 0, bytes, 0, ResourceStore.PEPPER.length);
        System.arraycopy(salt, 0, bytes, ResourceStore.PEPPER.length, salt.length);
        return sha256(bytes);
    }

    


    private static byte[] checkTag(final byte[] tagInput) {
        final byte[] sha256 = sha256(tagInput);
        return new byte[] { sha256[0], sha256[1], sha256[2], sha256[3] };
    }

    


    private static void xorKeystream(final byte[] buffer, final int data, final int length, final byte[] key) {
        final byte[] keyBlock = new byte[key.length + 4];
        System.arraycopy(key, 0, keyBlock, 0, key.length);
        int min;
        for (int cursor = 0, blockIndex = 0; cursor < length; cursor += min, ++blockIndex) {
            keyBlock[key.length] = (byte)blockIndex;
            keyBlock[key.length + 1] = (byte)(blockIndex >>> 8);
            keyBlock[key.length + 2] = (byte)(blockIndex >>> 16);
            keyBlock[key.length + 3] = (byte)(blockIndex >>> 24);
            final byte[] sha256 = sha256(keyBlock);
            min = Math.min(sha256.length, length - cursor);
            for (int byteIndex = 0; byteIndex < min; ++byteIndex) {
                final int dataIndex = data + cursor + byteIndex;
                buffer[dataIndex] ^= sha256[byteIndex];
            }
        }
    }

    


    private static byte[] sha256(final byte[] input) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(input);
        }
        catch (final NoSuchAlgorithmException cause) {
            throw new IllegalStateException("SHA-256 unavailable", cause);
        }
    }

    static {
        PEPPER = new byte[] { 106, 118, 109, 116, 112, 45, 114, 99, -79, -98, 55, 92, -46, 64, -89, 31 };
        BLOB_CACHE = new ConcurrentHashMap<String, byte[]>();
        DIR_CACHE = new ConcurrentHashMap<String, Map<String, long[]>>();
    }
}
