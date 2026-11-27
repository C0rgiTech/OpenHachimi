/*
 * Decompiled with CFR.
 */
package dev.openhachimi.security;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class NativeStringUtil {
    private static final SecureRandom RNG = new SecureRandom();
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private NativeStringUtil() {
    }

    public static byte[] e(String text) {
        byte[] raw = text.getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[raw.length];
        for (int i = 0; i < raw.length; ++i) {
            out[i] = (byte)(raw[i] ^ 0x42);
        }
        return out;
    }

    public static String d(byte[] data) {
        byte[] copy = new byte[data.length];
        for (int i = 0; i < data.length; ++i) {
            copy[i] = (byte)(data[i] ^ 0x42);
        }
        return new String(copy, StandardCharsets.UTF_8);
    }

    private static SecretKeySpec deriveKey(String password) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] keyBytes = md.digest(password.getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(keyBytes, "AES");
    }

    public static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        }
        catch (Exception e) {
            return new byte[32];
        }
    }

    public static String encryptToBase64(String plainText, String password) throws Exception {
        SecretKeySpec keySpec = NativeStringUtil.deriveKey(password);
        byte[] iv = new byte[12];
        RNG.nextBytes(iv);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec gcmSpec = new GCMParameterSpec(128, iv);
        cipher.init(1, (Key)keySpec, gcmSpec);
        byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
        ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + cipherText.length);
        byteBuffer.put(iv);
        byteBuffer.put(cipherText);
        return Base64.getEncoder().encodeToString(byteBuffer.array());
    }

    public static String decryptFromBase64(String base64CipherText, String password) throws Exception {
        SecretKeySpec keySpec = NativeStringUtil.deriveKey(password);
        byte[] cipherMessage = Base64.getDecoder().decode(base64CipherText);
        ByteBuffer byteBuffer = ByteBuffer.wrap(cipherMessage);
        byte[] iv = new byte[12];
        byteBuffer.get(iv);
        byte[] cipherText = new byte[byteBuffer.remaining()];
        byteBuffer.get(cipherText);
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        GCMParameterSpec gcmSpec = new GCMParameterSpec(128, iv);
        cipher.init(2, (Key)keySpec, gcmSpec);
        byte[] plainText = cipher.doFinal(cipherText);
        return new String(plainText, StandardCharsets.UTF_8);
    }
}

