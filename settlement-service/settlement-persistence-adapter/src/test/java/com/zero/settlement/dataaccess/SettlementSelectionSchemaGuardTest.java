package com.zero.settlement.dataaccess;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SettlementSelectionSchemaGuardTest {

    @Test
    void reportsMissingSelectionColumns() {
        Set<String> availableColumns = new LinkedHashSet<>(List.of(
                "selection_index",
                "selection_mask_1",
                "selection_mask_2"
        ));

        List<String> missing = SettlementSelectionSchemaGuard.missingColumns(
                availableColumns,
                List.of(
                        "selection_index",
                        "selection_key",
                        "selection_mask_1",
                        "selection_mask_2",
                        "selection_mask_3",
                        "selection_mask_4"
                )
        );

        assertThat(missing).containsExactly("selection_key", "selection_mask_3", "selection_mask_4");
    }

    @Test
    void returnsEmptyWhenAllColumnsAvailableIgnoringCase() {
        Set<String> availableColumns = new LinkedHashSet<>(List.of(
                "SELECTION_INDEX",
                "SELECTION_KEY",
                "SELECTION_MASK_1",
                "SELECTION_MASK_2",
                "SELECTION_MASK_3",
                "SELECTION_MASK_4"
        ));

        List<String> missing = SettlementSelectionSchemaGuard.missingColumns(
                availableColumns,
                List.of(
                        "selection_index",
                        "selection_key",
                        "selection_mask_1",
                        "selection_mask_2",
                        "selection_mask_3",
                        "selection_mask_4"
                )
        );

        assertThat(missing).isEmpty();
    }
}
