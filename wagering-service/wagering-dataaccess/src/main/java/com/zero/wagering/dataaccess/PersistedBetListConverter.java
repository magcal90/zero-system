package com.zero.wagering.dataaccess;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Converter
public class PersistedBetListConverter implements AttributeConverter<List<PersistedBet>, String> {

    private static final ObjectMapper MAPPER =   JsonMapper.builder().findAndAddModules().build()
            ;

    @Override
    public String convertToDatabaseColumn(List<PersistedBet> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "[]";
        }
        try {
            return MAPPER.writeValueAsString(attribute);
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to serialize bets", e);
        }
    }

    @Override
    public List<PersistedBet> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return MAPPER.readValue(dbData, MAPPER.getTypeFactory().constructCollectionType(List.class, PersistedBet.class));
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to deserialize bets", e);
        }
    }
}
