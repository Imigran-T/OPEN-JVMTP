package me.jumanji144.jvmtp.process;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Map;
import java.util.zip.Deflater;

public final class ResourceBlob {
    public static final String POINTER = "META-INF/jvmtp-rb";
    static final int SALT_LEN = 8;
    private static final int PAD_MAX = 47;
    private static final byte[] PEPPER = { 106, 118, 109, 116, 112, 45, 114, 99, -79, -98, 55, 92, -46, 64, -89, 31 };

    private ResourceBlob() {
    }

    public static String blobName(String name) {
        byte[] hash = sha256(name.getBytes(StandardCharsets.UTF_8));
        StringBuilder builder = new StringBuilder(hash.length * 2 + 9);
        builder.append("jvmtp-rb-");
        for (byte value : hash) {
            builder.append(Character.forDigit((value >> 4) & 15, 16));
            builder.append(Character.forDigit(value & 15, 16));
        }
        return builder.toString();
    }

    public static byte[] build(Map<String, byte[]> entries) {
        try {
            SecureRandom random = new SecureRandom();
            byte[] salt = new byte[SALT_LEN];
            random.nextBytes(salt);
            byte[] key = deriveKey(salt);
            ByteArrayOutputStream bodyBuffer = new ByteArrayOutputStream();
            DataOutputStream body = new DataOutputStream(bodyBuffer);
            body.write(checkTag(key));
            body.writeByte(0);
            body.writeShort(entries.size());
            writePad(body, random);
            ByteArrayOutputStream compressedBuffer = new ByteArrayOutputStream();
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                byte[] nameBytes = entry.getKey().getBytes(StandardCharsets.UTF_8);
                byte[] value = entry.getValue();
                byte[] compressed = deflate(value);
                body.writeShort(nameBytes.length);
                body.write(nameBytes);
                body.writeInt(value.length);
                body.writeInt(compressed.length);
                writePad(body, random);
                compressedBuffer.write(compressed);
            }
            body.write(compressedBuffer.toByteArray());
            body.flush();
            byte[] blob = new byte[SALT_LEN + bodyBuffer.size()];
            System.arraycopy(salt, 0, blob, 0, SALT_LEN);
            System.arraycopy(bodyBuffer.toByteArray(), 0, blob, SALT_LEN, bodyBuffer.size());
            xorKeystream(blob, SALT_LEN, blob.length - SALT_LEN, key);
            return blob;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void writePad(DataOutputStream dataOutput, SecureRandom random) throws IOException {
        int length = random.nextInt(PAD_MAX);
        dataOutput.writeByte(length);
        for (int i = 0; i < length; i++) {
            dataOutput.writeByte(random.nextInt(256));
        }
    }

    private static byte[] deflate(byte[] bytes) throws IOException {
        Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, true);
        deflater.setInput(bytes);
        deflater.finish();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        while (!deflater.finished()) {
            int count = deflater.deflate(buffer);
            output.write(buffer, 0, count);
        }
        deflater.end();
        return output.toByteArray();
    }

    private static byte[] deriveKey(byte[] bytes) {
        byte[] input = new byte[PEPPER.length + bytes.length];
        System.arraycopy(PEPPER, 0, input, 0, PEPPER.length);
        System.arraycopy(bytes, 0, input, PEPPER.length, bytes.length);
        return sha256(input);
    }

    private static byte[] checkTag(byte[] bytes) {
        byte[] digest = sha256(bytes);
        return new byte[] { digest[0], digest[1], digest[2], digest[3] };
    }

    private static void xorKeystream(byte[] bytes, int index, int index2, byte[] bytes2) {
        byte[] keyBlock = new byte[bytes2.length + 4];
        System.arraycopy(bytes2, 0, keyBlock, 0, bytes2.length);
        int min;
        for (int cursor = 0, blockIndex = 0; cursor < index2; cursor += min, ++blockIndex) {
            keyBlock[bytes2.length] = (byte) blockIndex;
            keyBlock[bytes2.length + 1] = (byte) (blockIndex >>> 8);
            keyBlock[bytes2.length + 2] = (byte) (blockIndex >>> 16);
            keyBlock[bytes2.length + 3] = (byte) (blockIndex >>> 24);
            byte[] digest = sha256(keyBlock);
            min = Math.min(digest.length, index2 - cursor);
            for (int byteIndex = 0; byteIndex < min; ++byteIndex) {
                bytes[index + cursor + byteIndex] ^= digest[byteIndex];
            }
        }
    }

    private static byte[] sha256(byte[] bytes) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static void initNative() {
    }
}
