package com.zero.wagering.application.web;

import com.zero.common.domain.BetSelection;
import com.zero.common.domain.bets.BetPoolType;
import com.zero.common.domain.bets.BetSelectionBitmapCodec;
import com.zero.common.domain.bets.BetTypeDefinition;

final class SelectionDisplayMapper {

    private SelectionDisplayMapper() {
    }

    static String toDisplay(BetSelection selection) {
        if (selection == null) {
            return null;
        }
        return betType(selection.poolType())
                .map(type -> decode(type, selection))
                .orElseGet(() -> String.join("/", selection.placeMasksHex()));
    }

    private static java.util.Optional<BetTypeDefinition> betType(BetPoolType poolType) {
        if (poolType == null) {
            return java.util.Optional.empty();
        }
        return switch (poolType) {
            case WIN -> java.util.Optional.of(BetTypeDefinition.WIN);
            case PLACE -> java.util.Optional.of(BetTypeDefinition.PLA);
            case FORECAST -> java.util.Optional.of(BetTypeDefinition.FCT);
            case PLACE_FORECAST -> java.util.Optional.of(BetTypeDefinition.PFT);
            case TIERCE -> java.util.Optional.of(BetTypeDefinition.TCE);
            case TRIO -> java.util.Optional.of(BetTypeDefinition.TRI);
            case QUADRO -> java.util.Optional.of(BetTypeDefinition.QDO);
            case QUARTET -> java.util.Optional.of(BetTypeDefinition.QTT);
            case TRIPLE_TRIO -> java.util.Optional.of(BetTypeDefinition.TTT);
            case ROLL_WIN -> java.util.Optional.of(BetTypeDefinition.ROLL_WIN);
        };
    }

    private static String decode(BetTypeDefinition type, BetSelection selection) {
        try {
            return BetSelectionBitmapCodec.decode(type, selection.selectionFormat(), selection.placeMasks());
        } catch (RuntimeException ignored) {
            return String.join("/", selection.placeMasksHex());
        }
    }
}
