package com.zero.settlement.dataaccess;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(
        prefix = "zero.settlement.schema",
        name = "enforce-selection-columns",
        havingValue = "true",
        matchIfMissing = true
)
class SettlementSelectionSchemaGuard implements ApplicationRunner {

    private static final List<String> REQUIRED_SELECTION_COLUMNS = List.of(
            "selection_index",
            "selection_key",
            "selection_mask_1",
            "selection_mask_2",
            "selection_mask_3",
            "selection_mask_4"
    );

    private final JdbcTemplate jdbcTemplate;

    SettlementSelectionSchemaGuard(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        assertRequiredColumns("settlement_bet");
        assertRequiredColumns("bet_settlement");
    }

    private void assertRequiredColumns(String tableName) {
        Set<String> availableColumns = new LinkedHashSet<>(jdbcTemplate.queryForList(
                """
                SELECT LOWER(column_name)
                FROM information_schema.columns
                WHERE LOWER(table_schema) = 'public'
                  AND LOWER(table_name) = ?
                """,
                String.class,
                tableName
        ));
        List<String> missingColumns = missingColumns(availableColumns, REQUIRED_SELECTION_COLUMNS);
        if (!missingColumns.isEmpty()) {
            throw new IllegalStateException(
                    "Outdated schema detected for table '%s'; missing required columns: %s. "
                            .formatted(tableName, String.join(", ", missingColumns))
                            + "Run settlement DB migrations before starting the service."
            );
        }
    }

    static List<String> missingColumns(Set<String> availableColumns, List<String> requiredColumns) {
        Set<String> normalized = availableColumns == null
                ? Set.of()
                : availableColumns.stream()
                .map(String::toLowerCase)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return requiredColumns.stream()
                .map(String::toLowerCase)
                .filter(required -> !normalized.contains(required))
                .toList();
    }
}
