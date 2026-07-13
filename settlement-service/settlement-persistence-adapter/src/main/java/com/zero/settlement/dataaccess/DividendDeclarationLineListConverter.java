package com.zero.settlement.dataaccess;

import com.zero.settlement.domain.core.resulting.DividendDeclarationLine;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Converter
class DividendDeclarationLineListConverter implements AttributeConverter<List<DividendDeclarationLine>, String> {

    @Override
    public String convertToDatabaseColumn(List<DividendDeclarationLine> attribute) {
        if (attribute == null || attribute.isEmpty()) {
            return "";
        }
        return attribute.stream()
                .map(row -> String.join("|",
                        row.selectionKey(),
                        row.theoreticalAllocationWeight().toPlainString(),
                        row.finalPayoutAllocationWeight().toPlainString(),
                        row.winningUnits().toPlainString(),
                        row.rawDividend().toPlainString(),
                        row.declaredDividend().toPlainString(),
                        row.dividendPayable().toPlainString(),
                        row.fraction().toPlainString(),
                        row.subsidyTopUp().toPlainString(),
                        row.status()
                ))
                .collect(Collectors.joining(";"));
    }

    @Override
    public List<DividendDeclarationLine> convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) {
            return List.of();
        }
        List<DividendDeclarationLine> rows = new ArrayList<>();
        for (String token : dbData.split(";")) {
            if (token.isBlank()) {
                continue;
            }
            String[] parts = token.split("\\|", 10);
            if (parts.length == 10) {
                rows.add(new DividendDeclarationLine(
                        parts[0],
                        decimal(parts[1]),
                        decimal(parts[2]),
                        decimal(parts[3]),
                        decimal(parts[4]),
                        decimal(parts[5]),
                        decimal(parts[6]),
                        decimal(parts[7]),
                        decimal(parts[8]),
                        parts[9]
                ));
            }
        }
        return List.copyOf(rows);
    }

    private BigDecimal decimal(String value) {
        return value == null || value.isBlank() ? BigDecimal.ZERO : new BigDecimal(value);
    }
}
