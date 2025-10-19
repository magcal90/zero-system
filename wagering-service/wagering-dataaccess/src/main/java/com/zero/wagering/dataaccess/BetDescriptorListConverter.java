package com.zero.wagering.dataaccess;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Converter
class BetDescriptorListConverter implements AttributeConverter<List<PersistedBetDescriptor>, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

    @Override
    public String convertToDatabaseColumn(List<PersistedBetDescriptor> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "[]";
        }
        try {
            return MAPPER.writeValueAsString(attribute);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize bet descriptors", e);
        }
    }

    @Override
    public List<PersistedBetDescriptor> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return MAPPER.readValue(
                    dbData,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, PersistedBetDescriptor.class)
            );
        } catch (IOException e) {
            throw new IllegalStateException("Failed to deserialize bet descriptors", e);
        }
    }
}
