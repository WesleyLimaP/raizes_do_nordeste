package com.uninter.raiazesdonordeste.core.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PiiEncryptionServiceTest {
    private static final String KEY = "MTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTI=";

    @Test
    void deveCriptografarEDescriptografarCpf() {
        PiiEncryptionService service = new PiiEncryptionService(KEY);

        String encrypted = service.encrypt("12345678909");

        assertTrue(encrypted.startsWith("v1:"));
        assertNotEquals("12345678909", encrypted);
        assertEquals("12345678909", service.decrypt(encrypted));
    }

    @Test
    void deveGerarCiphertextDiferenteParaCadaGravacao() {
        PiiEncryptionService service = new PiiEncryptionService(KEY);

        assertNotEquals(service.encrypt("12345678909"), service.encrypt("12345678909"));
    }
}
