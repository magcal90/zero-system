package com.zero.dividend.dataaccess;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Converter
class IntegerBigDecimalMapConverter implements AttributeConverter<Map<Integer, BigDecimal>, String> {

    private static final ObjectMapper MAPPER = JsonMapper.builder().findAndAddModules().build();

    @Override
    public String convertToDatabaseColumn(Map<Integer, BigDecimal> attribute) {
        Map<Integer, BigDecimal> value = attribute == null ? Collections.emptyMap() : attribute;
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JacksonException e) {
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
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to deserialize integer -> BigDecimal map", e);
        }
    }
}
