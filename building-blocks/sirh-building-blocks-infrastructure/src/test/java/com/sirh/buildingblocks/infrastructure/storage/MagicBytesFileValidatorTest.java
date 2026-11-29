package com.sirh.buildingblocks.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileValidator;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MagicBytesFileValidatorTest {

    private final MagicBytesFileValidator validator = new MagicBytesFileValidator(1024 * 1024);

    @Test
    void shouldAcceptValidPdfAndImageSignatures() {
        byte[] pdf = "%PDF-1.7\n1 0 obj\n".getBytes(StandardCharsets.US_ASCII);
        FileValidator.ValidatedFile validatedPdf = validator.validate("contract.pdf", pdf, Set.of("pdf"));
        assertThat(validatedPdf.detectedMimeType()).isEqualTo("application/pdf");
        assertThat(validatedPdf.extension()).isEqualTo("pdf");

        byte[] png = new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        FileValidator.ValidatedFile validatedPng = validator.validate("id.png", png, Set.of("png"));
        assertThat(validatedPng.detectedMimeType()).isEqualTo("image/png");

        byte[] jpeg = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00};
        FileValidator.ValidatedFile validatedJpg = validator.validate("photo.jpg", jpeg, Set.of("jpg", "jpeg"));
        assertThat(validatedJpg.detectedMimeType()).isEqualTo("image/jpeg");

        byte[] webp = "RIFF1234WEBP....".getBytes(StandardCharsets.US_ASCII);
        FileValidator.ValidatedFile validatedWebp = validator.validate("badge.webp", webp, Set.of("webp"));
        assertThat(validatedWebp.detectedMimeType()).isEqualTo("image/webp");
    }

    @Test
    void shouldRejectSpoofedPdfExtensionAndDisallowedFiles() {
        byte[] fakePdf = "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> validator.validate("evil.pdf", fakePdf, Set.of("pdf")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("binary signature");

        assertThatThrownBy(() -> validator.validate("malware.exe", fakePdf, Set.of("pdf")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("not allowed");
    }

    @Test
    void shouldRejectOversizedFiles() {
        MagicBytesFileValidator tinyValidator = new MagicBytesFileValidator(16);
        byte[] oversized = "%PDF-1.7-more-than-16-bytes-payload".getBytes(StandardCharsets.US_ASCII);

        assertThatThrownBy(() -> tinyValidator.validate("big.pdf", oversized, Set.of("pdf")))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("maximum allowed size");
    }
}
