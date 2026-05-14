package com.oyko.shared;

import com.oyko.shared.security.EncryptedStringConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EncryptedStringConverterTest {

    private EncryptedStringConverter converter;

    @BeforeEach
    void setUp() {
        // 32 bytes = 256 bits for AES-256
        byte[] key = new byte[32];
        for (int i = 0; i < 32; i++) key[i] = (byte) (i + 1);
        String base64Key = Base64.getEncoder().encodeToString(key);
        converter = new EncryptedStringConverter(base64Key);
    }

    @Test
    void shouldEncryptAndDecrypt() {
        String original = "my-secret-access-token-12345";

        String encrypted = converter.convertToDatabaseColumn(original);
        assertThat(encrypted).isNotEqualTo(original);

        String decrypted = converter.convertToEntityAttribute(encrypted);
        assertThat(decrypted).isEqualTo(original);
    }

    @Test
    void shouldReturnNull_whenInputIsNull() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }

    @Test
    void shouldProduceDifferentCiphertext_forSameInput() {
        String original = "same-token";

        String encrypted1 = converter.convertToDatabaseColumn(original);
        String encrypted2 = converter.convertToDatabaseColumn(original);

        assertThat(encrypted1).isNotEqualTo(encrypted2);

        assertThat(converter.convertToEntityAttribute(encrypted1)).isEqualTo(original);
        assertThat(converter.convertToEntityAttribute(encrypted2)).isEqualTo(original);
    }

    @Test
    void shouldFailDecryption_whenCiphertextTampered() {
        String original = "sensitive-data";
        String encrypted = converter.convertToDatabaseColumn(original);

        byte[] bytes = Base64.getDecoder().decode(encrypted);
        bytes[bytes.length - 1] ^= 0xFF;
        String tampered = Base64.getEncoder().encodeToString(bytes);

        assertThatThrownBy(() -> converter.convertToEntityAttribute(tampered))
            .isInstanceOf(RuntimeException.class)
            .hasMessageContaining("Decryption failed");
    }
}
