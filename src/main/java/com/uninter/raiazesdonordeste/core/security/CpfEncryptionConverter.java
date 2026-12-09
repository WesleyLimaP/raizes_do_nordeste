package com.uninter.raiazesdonordeste.core.security;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.stereotype.Component;

@Component
@Converter
public class CpfEncryptionConverter implements AttributeConverter<String, String> {
    private final PiiEncryptionService encryptionService;

    public CpfEncryptionConverter(PiiEncryptionService encryptionService) {
        this.encryptionService = encryptionService;
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        return encryptionService.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String column) {
        return encryptionService.decrypt(column);
    }
}
