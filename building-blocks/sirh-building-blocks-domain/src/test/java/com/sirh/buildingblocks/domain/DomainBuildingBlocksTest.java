package com.sirh.buildingblocks.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class DomainBuildingBlocksTest {

    @Test
    void uuidV7GeneratorShouldProduceVersion7Identifiers() {
        UUID first = UuidV7Generator.nextId();
        UUID second = UuidV7Generator.nextId();

        assertThat(first.version()).isEqualTo(7);
        assertThat(second.version()).isEqualTo(7);
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void slugGeneratorShouldNormalizeFrenchAccentsAndPunctuation() {
        assertThat(SlugGenerator.toSlug("Siège Social — Île-de-France!")).isEqualTo("siege-social-ile-de-france");
        assertThat(SlugGenerator.toSlug("  Nova Conseil  ")).isEqualTo("nova-conseil");
        assertThat(SlugGenerator.toSlug("   ")).isEmpty();
    }

    @Test
    void siretValidatorShouldAcceptValidLuhnSiretAndRejectInvalidOnes() {
        assertThat(SiretValidator.isValid("73282932000074")).isTrue();
        assertThat(SiretValidator.isValid("732 829 320 00074")).isTrue();
        assertThat(SiretValidator.isValid("73282932000075")).isFalse();
        assertThat(SiretValidator.isValid("12345")).isFalse();
        assertThat(SiretValidator.isValid("ABC82932000074")).isFalse();
        assertThat(SiretValidator.isValid(null)).isFalse();
    }
}
