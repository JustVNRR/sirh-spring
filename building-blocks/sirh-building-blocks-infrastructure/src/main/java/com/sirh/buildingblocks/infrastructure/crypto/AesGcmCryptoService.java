package com.sirh.buildingblocks.infrastructure.crypto;

import com.sirh.buildingblocks.application.DataProtectorService;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Objects;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Application-level AES-256-GCM authenticated encryption service (ADR-05).
 * Format: [12-byte random IV][ciphertext + 128-bit GCM authentication tag].
 */
public final class AesGcmCryptoService implements DataProtectorService {

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public AesGcmCryptoService(String masterKey) {
        if (masterKey == null || masterKey.length() < 32) {
            throw new IllegalArgumentException("Encryption master key must be at least 32 characters long.");
        }
        this.secretKey = deriveAes256Key(masterKey);
    }

    private static SecretKey deriveAes256Key(String masterKey) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = sha256.digest(masterKey.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(keyBytes, ALGORITHM);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Unable to initialize SHA-256 key derivation", e);
        }
    }

    @Override
    public byte[] encryptBytes(byte[] plaintext) {
        Objects.requireNonNull(plaintext, "Plaintext bytes must not be null");
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] cipherBytes = cipher.doFinal(plaintext);

            ByteBuffer buffer = ByteBuffer.allocate(IV_LENGTH_BYTES + cipherBytes.length);
            buffer.put(iv);
            buffer.put(cipherBytes);
            return buffer.array();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("AES-256-GCM encryption failed", e);
        }
    }

    @Override
    public byte[] decryptBytes(byte[] ciphertext) {
        Objects.requireNonNull(ciphertext, "Ciphertext bytes must not be null");
        if (ciphertext.length <= IV_LENGTH_BYTES + (TAG_LENGTH_BITS / 8)) {
            throw new IllegalArgumentException("Invalid AES-256-GCM payload length");
        }
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            System.arraycopy(ciphertext, 0, iv, 0, IV_LENGTH_BYTES);

            int encryptedLength = ciphertext.length - IV_LENGTH_BYTES;
            byte[] encryptedData = new byte[encryptedLength];
            System.arraycopy(ciphertext, IV_LENGTH_BYTES, encryptedData, 0, encryptedLength);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            return cipher.doFinal(encryptedData);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("AES-256-GCM decryption failed or authentication tag mismatch", e);
        }
    }

    @Override
    public String encryptString(String plaintext) {
        if (plaintext == null) {
            return null;
        }
        byte[] encrypted = encryptBytes(plaintext.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    @Override
    public String decryptString(String ciphertext) {
        if (ciphertext == null) {
            return null;
        }
        byte[] decoded = Base64.getDecoder().decode(ciphertext);
        byte[] decrypted = decryptBytes(decoded);
        return new String(decrypted, StandardCharsets.UTF_8);
    }
}
