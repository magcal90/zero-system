package com.zero.eventinfo.dataaccess.race.entity;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

@Converter
class SelectionTotalsCentsConverter implements AttributeConverter<Map<String, Long>, String> {

    private static final ObjectMapper MAPPER = JsonMapper.builder().findAndAddModules().build();

    @Override
    public String convertToDatabaseColumn(Map<String, Long> attribute) {
        Map<String, Long> value = attribute == null ? Collections.emptyMap() : attribute;
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to serialize selection totals", e);
        }
    }

    @Override
    public Map<String, Long> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return Collections.emptyMap();
        }
        try {
            return MAPPER.readValue(dbData, MAPPER.getTypeFactory()
                    .constructMapType(LinkedHashMap.class, String.class, Long.class));
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to deserialize selection totals", e);
        }
    }
}
