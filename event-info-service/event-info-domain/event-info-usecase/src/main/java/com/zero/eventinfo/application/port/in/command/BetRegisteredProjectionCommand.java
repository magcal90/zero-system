package com.zero.eventinfo.application.port.in.command;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public record BetRegisteredProjectionCommand(UUID poolId,
                                             long poolTotalCents,
                                             String selectionKey,
                                             long selectionMask1,
                                             long selectionMask2,
                                             long selectionMask3,
                                             long selectionMask4,
                                             long selectionTotalCents,
                                             Instant occurredAt) {
    public BetRegisteredProjectionCommand {
        Objects.requireNonNull(poolId, "poolId must not be null");
        if (poolTotalCents < 0) {
            throw new IllegalArgumentException("poolTotalCents must be non-negative");
        }
        if (selectionTotalCents < 0) {
            throw new IllegalArgumentException("selectionTotalCents must be non-negative");
        }
        selectionKey = selectionKey == null || selectionKey.isBlank() ? null : selectionKey.trim().toUpperCase(java.util.Locale.ROOT);
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
    }

    public BetRegisteredProjectionCommand(UUID poolId,
                                          long poolTotalCents,
                                          String selectionKey,
                                          long selectionTotalCents,
                                          Instant occurredAt) {
        this(poolId, poolTotalCents, selectionKey,
                mask(selectionKey, 1), mask(selectionKey, 2), mask(selectionKey, 3), mask(selectionKey, 4),
                selectionTotalCents, occurredAt);
    }

    public BetRegisteredProjectionCommand(UUID poolId,
                                          long poolTotalCents,
                                          Instant occurredAt) {
        this(poolId, poolTotalCents, null, 0L, occurredAt);
    }

    public boolean hasSelectionMasks() {
        return selectionMask1 != 0L || selectionMask2 != 0L || selectionMask3 != 0L || selectionMask4 != 0L;
    }

    private static long mask(String selectionKey, int position) {
        long[] masks = masks(selectionKey);
        return position > 0 && position <= masks.length ? masks[position - 1] : 0L;
    }

    private static long[] masks(String selectionKey) {
        if (selectionKey == null || selectionKey.isBlank()) {
            return new long[] {0L, 0L, 0L, 0L};
        }
        String normalized = selectionKey.trim().toUpperCase(Locale.ROOT);
        int separator = normalized.indexOf(':');
        if (separator <= 0 || separator >= normalized.length() - 1) {
            return new long[] {0L, 0L, 0L, 0L};
        }
        String poolType = normalized.substring(0, separator);
        String display = normalized.substring(separator + 1);
        try {
            List<Long> parsed = switch (poolType) {
                case "TIERCE", "QUARTET", "ROLL_WIN" -> parseMasks(display, "-");
                default -> List.of(union(parseMasks(display, ",")));
            };
            long[] masks = new long[] {0L, 0L, 0L, 0L};
            for (int i = 0; i < parsed.size() && i < masks.length; i++) {
                masks[i] = parsed.get(i);
            }
            return masks;
        } catch (IllegalArgumentException ex) {
            return new long[] {0L, 0L, 0L, 0L};
        }
    }

    private static List<Long> parseMasks(String display, String separator) {
        if (display == null || display.isBlank()) {
            return List.of();
        }
        String[] parts = display.split(java.util.regex.Pattern.quote(separator));
        List<Long> masks = new ArrayList<>(parts.length);
        for (String part : parts) {
            int runner = Integer.parseInt(part.trim());
            if (runner <= 0) {
                throw new IllegalArgumentException("runner must be positive");
            }
            masks.add(1L << (runner - 1));
        }
        return masks;
    }

    private static long union(List<Long> masks) {
        long union = 0L;
        for (Long mask : masks) {
            if (mask != null) {
                union |= mask;
            }
        }
        return union;
    }
}
