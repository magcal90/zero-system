package com.zero.dividend.dataaccess;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Converter
class IntegerBigDecimalMapConverter implements AttributeConverter<Map<Integer, BigDecimal>, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

    @Override
    public String convertToDatabaseColumn(Map<Integer, BigDecimal> attribute) {
        Map<Integer, BigDecimal> value = attribute == null ? Collections.emptyMap() : attribute;
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize integer -> BigDecimal map", e);
        }
    }

    @Override
    public Map<Integer, BigDecimal> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return MAPPER.readValue(dbData, MAPPER.getTypeFactory()
                    .constructMapType(HashMap.class, Integer.class, BigDecimal.class));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to deserialize integer -> BigDecimal map", e);
        }
    }
}
