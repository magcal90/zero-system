package com.zero.common.domain.bets;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;

/**
 * Canonical bet types the common domain understands for bitmap encoding tests.
 * Mirrors docs/schemas/bets/bet-types.yaml at a lightweight level.
 */
public enum BetTypeDefinition {

    WIN("WIN", StorageKind.UNION_MASK, 0, 1, 0, 0, EnumSet.of(SelectionFormat.SIMPLE, SelectionFormat.BOX)),
    PLA("PLA", StorageKind.UNION_MASK, 0, 1, 0, 0, EnumSet.of(SelectionFormat.SIMPLE, SelectionFormat.BOX)),
    FCT("FCT", StorageKind.POSITION_MASKS, 2, 0, 0, 0, EnumSet.of(SelectionFormat.SIMPLE, SelectionFormat.BOX, SelectionFormat.BANKER)),
    PFT("PFT", StorageKind.UNION_MASK, 0, 2, 0, 0, EnumSet.of(SelectionFormat.SIMPLE, SelectionFormat.BOX)),
    TCE("TCE", StorageKind.POSITION_MASKS, 3, 0, 0, 0, EnumSet.of(SelectionFormat.SIMPLE, SelectionFormat.BOX, SelectionFormat.BANKER, SelectionFormat.DOUBLE_BANKER, SelectionFormat.SYSTEM)),
    TRI("TRI", StorageKind.UNION_MASK, 0, 3, 0, 0, EnumSet.of(SelectionFormat.SIMPLE, SelectionFormat.BOX, SelectionFormat.BANKER, SelectionFormat.SYSTEM)),
    QDO("QDO", StorageKind.UNION_MASK, 0, 4, 0, 0, EnumSet.of(SelectionFormat.SIMPLE, SelectionFormat.BOX, SelectionFormat.BANKER, SelectionFormat.DOUBLE_BANKER, SelectionFormat.SYSTEM)),
    QTT("QTT", StorageKind.POSITION_MASKS, 4, 0, 0, 0, EnumSet.of(SelectionFormat.SIMPLE, SelectionFormat.BOX, SelectionFormat.BANKER, SelectionFormat.DOUBLE_BANKER, SelectionFormat.SYSTEM)),
    ROLL_WIN("ROLL_WIN", StorageKind.MULTI_LEG_UNION_MASK, 0, 1, 0, 1, EnumSet.of(SelectionFormat.SIMPLE, SelectionFormat.SYSTEM)),
    TTT("TTT", StorageKind.MULTI_LEG_UNION_MASK, 0, 0, 3, 3, EnumSet.of(SelectionFormat.SIMPLE, SelectionFormat.BOX, SelectionFormat.BANKER, SelectionFormat.SYSTEM));

    private final String code;
    private final StorageKind storageKind;
    private final int positionCount;
    private final int selectionSetSize;
    private final int legCount;
    private final int legSelectionSize;
    private final EnumSet<SelectionFormat> supportedFormats;

    BetTypeDefinition(String code,
                      StorageKind storageKind,
                      int positionCount,
                      int selectionSetSize,
                      int legCount,
                      int legSelectionSize,
                      EnumSet<SelectionFormat> supportedFormats) {
        this.code = code;
        this.storageKind = storageKind;
        this.positionCount = positionCount;
        this.selectionSetSize = selectionSetSize;
        this.legCount = legCount;
        this.legSelectionSize = legSelectionSize;
        this.supportedFormats = EnumSet.copyOf(supportedFormats);
    }

    public String code() {
        return code;
    }

    public StorageKind storageKind() {
        return storageKind;
    }

    public int positionCount() {
        return positionCount;
    }

    public int selectionSetSize() {
        return selectionSetSize;
    }

    public int legCount() {
        return legCount;
    }

    public int legSelectionSize() {
        return legSelectionSize;
    }

    public boolean supports(SelectionFormat format) {
        return supportedFormats.contains(format);
    }

    public EnumSet<SelectionFormat> formats() {
        return EnumSet.copyOf(supportedFormats);
    }

    public static Optional<BetTypeDefinition> fromCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String normalized = code.toUpperCase(Locale.ROOT);
        if ("TTR".equals(normalized)) {
            normalized = "TTT";
        }
        for (BetTypeDefinition value : values()) {
            if (value.code.equals(normalized)) {
                return Optional.of(value);
            }
        }
        return Optional.empty();
    }
}
