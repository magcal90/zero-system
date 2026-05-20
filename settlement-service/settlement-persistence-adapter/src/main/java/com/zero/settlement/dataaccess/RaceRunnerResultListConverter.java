package com.zero.settlement.dataaccess;

import com.zero.common.domain.events.race.RaceRunnerResult;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Converter
class RaceRunnerResultListConverter implements AttributeConverter<List<RaceRunnerResult>, String> {

    @Override
    public String convertToDatabaseColumn(List<RaceRunnerResult> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "";
        }
        return attribute.stream()
                .map(result -> result.position() + "," + result.runnerNumber() + "," + result.deadHeat())
                .collect(Collectors.joining(";"));
    }

    @Override
    public List<RaceRunnerResult> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return List.of();
        }
        List<RaceRunnerResult> results = new ArrayList<>();
        for (String token : dbData.split(";")) {
            if (token.isBlank()) {
                continue;
            }
            String[] parts = token.split(",", 3);
            if (parts.length == 3) {
                results.add(new RaceRunnerResult(
                        Integer.parseInt(parts[0]),
                        parts[1],
                        Boolean.parseBoolean(parts[2])
                ));
            }
        }
        return List.copyOf(results);
    }
}
