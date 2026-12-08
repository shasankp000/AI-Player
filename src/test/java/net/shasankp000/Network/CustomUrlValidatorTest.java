package net.shasankp000.Network;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class CustomUrlValidatorTest {

    @Test
    void blankIsAllowed() {
        assertNull(CustomUrlValidator.validate(""));
        assertNull(CustomUrlValidator.validate(null));
    }

    @Test
    void acceptsHttpsAndLoopback() {
        assertNull(CustomUrlValidator.validate("https://api.example.com/v1/chat/completions"));
        assertNull(CustomUrlValidator.validate("http://127.0.0.1:1234/v1"));
    }

    @Test
    void rejectsNonHttpSchemes() {
        assertNotNull(CustomUrlValidator.validate("file:///etc/passwd"));
        assertNotNull(CustomUrlValidator.validate("ftp://example.com"));
    }

    @Test
    void rejectsMetadataAndLinkLocal() {
        assertNotNull(CustomUrlValidator.validate("http://169.254.169.254/latest/meta-data"));
        assertNotNull(CustomUrlValidator.validate("http://metadata.google.internal/"));
    }

    @Test
    void rejectsEmbeddedCredentialsAndGarbage() {
        assertNotNull(CustomUrlValidator.validate("https://user:pw@example.com"));
        assertNotNull(CustomUrlValidator.validate("not a url"));
    }
}
