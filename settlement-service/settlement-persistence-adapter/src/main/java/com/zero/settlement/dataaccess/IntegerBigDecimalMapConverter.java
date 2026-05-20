package com.zero.settlement.dataaccess;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Converter
class IntegerBigDecimalMapConverter implements AttributeConverter<Map<Integer, BigDecimal>, String> {

    @Override
    public String convertToDatabaseColumn(Map<Integer, BigDecimal> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "";
        }
        return attribute.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue().toPlainString())
                .collect(Collectors.joining(";"));
    }

    @Override
    public Map<Integer, BigDecimal> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return Map.of();
        }
        Map<Integer, BigDecimal> values = new LinkedHashMap<>();
        for (String token : dbData.split(";")) {
            if (token.isBlank()) {
                continue;
            }
            String[] parts = token.split("=", 2);
            if (parts.length == 2) {
                values.put(Integer.parseInt(parts[0]), new BigDecimal(parts[1]));
            }
        }
        return values;
    }
}
