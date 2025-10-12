package com.zero.dividend.dataaccess;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zero.common.domain.events.race.RaceRunnerResult;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

@Converter
class RaceRunnerResultListConverter implements AttributeConverter<List<RaceRunnerResult>, String> {

    private static final ObjectMapper MAPPER = new ObjectMapper().findAndRegisterModules();

    @Override
    public String convertToDatabaseColumn(List<RaceRunnerResult> attribute) {
        List<RaceRunnerResult> value = attribute == null ? List.of() : attribute;
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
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
        } catch (IOException e) {
            throw new IllegalStateException("Failed to deserialize race runner results", e);
        }
    }
}
