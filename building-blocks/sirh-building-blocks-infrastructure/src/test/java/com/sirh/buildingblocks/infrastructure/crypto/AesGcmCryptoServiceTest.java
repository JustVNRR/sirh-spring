package com.sirh.buildingblocks.infrastructure.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class AesGcmCryptoServiceTest {

    private static final String TEST_KEY = "unit-test-encryption-master-key-minimum-32-chars!";

    @Test
    void shouldEncryptAndDecryptBytesAndStringsWithUniqueIvs() {
        AesGcmCryptoService service = new AesGcmCryptoService(TEST_KEY);
        byte[] plaintext = "Confidential HR Document Payload".getBytes(StandardCharsets.UTF_8);

        byte[] firstCiphertext = service.encryptBytes(plaintext);
        byte[] secondCiphertext = service.encryptBytes(plaintext);

        assertThat(firstCiphertext).isNotEqualTo(plaintext);
        assertThat(firstCiphertext).isNotEqualTo(secondCiphertext);
        assertThat(service.decryptBytes(firstCiphertext)).isEqualTo(plaintext);
        assertThat(service.decryptBytes(secondCiphertext)).isEqualTo(plaintext);

        String encryptedPii = service.encryptString("1 90 05 75 112 045 88");
        assertThat(encryptedPii).isNotEqualTo("1 90 05 75 112 045 88");
        assertThat(service.decryptString(encryptedPii)).isEqualTo("1 90 05 75 112 045 88");
    }

    @Test
    void shouldRejectTamperedCiphertext() {
        AesGcmCryptoService service = new AesGcmCryptoService(TEST_KEY);
        byte[] encrypted = service.encryptBytes("Integrity check".getBytes(StandardCharsets.UTF_8));
        encrypted[encrypted.length - 1] ^= 0x01;

        assertThatThrownBy(() -> service.decryptBytes(encrypted))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("decryption failed");
    }
}
