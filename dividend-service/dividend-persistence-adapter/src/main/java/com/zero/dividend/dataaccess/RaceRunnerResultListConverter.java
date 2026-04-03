package com.zero.dividend.dataaccess;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.zero.common.domain.events.race.RaceRunnerResult;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

@Converter
class RaceRunnerResultListConverter implements AttributeConverter<List<RaceRunnerResult>, String> {

    private static final ObjectMapper MAPPER = JsonMapper.builder().findAndAddModules().build();

    @Override
    public String convertToDatabaseColumn(List<RaceRunnerResult> attribute) {
        List<RaceRunnerResult> value = attribute == null ? List.of() : attribute;
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to serialize race runner results", e);
        }
    }

    @Override
    public List<RaceRunnerResult> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(dbData, MAPPER.getTypeFactory()
                    .constructCollectionType(List.class, RaceRunnerResult.class));
        } catch (JacksonException e) {
            throw new IllegalStateException("Failed to deserialize race runner results", e);
        }
    }
}
