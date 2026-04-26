package com.zero.eventinfo.domain.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public record SelectionRef(long selectionMask1,
                           long selectionMask2,
                           long selectionMask3,
                           long selectionMask4,
                           boolean ordered) {

    public SelectionRef {
        if (selectionMask1 < 0 || selectionMask2 < 0 || selectionMask3 < 0 || selectionMask4 < 0) {
            throw new IllegalArgumentException("selection masks must be >= 0");
        }
        if (selectionMask1 == 0 && selectionMask2 == 0 && selectionMask3 == 0 && selectionMask4 == 0) {
            throw new IllegalArgumentException("at least one selection mask is required");
        }
    }

    public static SelectionRef fromMasks(long selectionMask1,
                                         long selectionMask2,
                                         long selectionMask3,
                                         long selectionMask4) {
        return new SelectionRef(selectionMask1, selectionMask2, selectionMask3, selectionMask4,
                selectionMask2 != 0L || selectionMask3 != 0L || selectionMask4 != 0L);
    }

    public static Optional<SelectionRef> fromSelectionKey(String selectionKey) {
        if (selectionKey == null || selectionKey.isBlank()) {
            return Optional.empty();
        }
        String normalized = selectionKey.trim().toUpperCase(Locale.ROOT);
        int separator = normalized.indexOf(':');
        if (separator <= 0 || separator >= normalized.length() - 1) {
            return Optional.empty();
        }
        String poolType = normalized.substring(0, separator);
        String display = normalized.substring(separator + 1);
        try {
            return switch (poolType) {
                case "TIERCE", "QUARTET", "ROLL_WIN" -> Optional.of(ordered(parseMasks(display, "-")));
                default -> Optional.of(unordered(parseMasks(display, ",")));
            };
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private static SelectionRef unordered(List<Long> masks) {
        long union = 0L;
        for (Long mask : masks) {
            if (mask != null) {
                union |= mask;
            }
        }
        return new SelectionRef(union, 0L, 0L, 0L, false);
    }

    private static SelectionRef ordered(List<Long> masks) {
        long[] normalized = new long[] {0L, 0L, 0L, 0L};
        for (int i = 0; i < masks.size() && i < normalized.length; i++) {
            Long mask = masks.get(i);
            normalized[i] = mask == null ? 0L : mask;
        }
        return new SelectionRef(normalized[0], normalized[1], normalized[2], normalized[3], true);
    }

    public String display() {
        if (ordered) {
            return displayOrdered();
        }
        return displayUnordered(selectionMask1);
    }

    private String displayOrdered() {
        List<String> parts = new ArrayList<>(4);
        parts.add(displayUnordered(selectionMask1));
        if (selectionMask2 != 0L || selectionMask3 != 0L || selectionMask4 != 0L) {
            parts.add(displayUnordered(selectionMask2));
        }
        if (selectionMask3 != 0L || selectionMask4 != 0L) {
            parts.add(displayUnordered(selectionMask3));
        }
        if (selectionMask4 != 0L) {
            parts.add(displayUnordered(selectionMask4));
        }
        return String.join("-", parts);
    }

    private static String displayUnordered(long mask) {
        List<String> runners = new ArrayList<>();
        long remaining = mask;
        int bit = 0;
        while (remaining != 0L) {
            if ((remaining & 1L) == 1L) {
                runners.add(String.valueOf(bit + 1));
            }
            bit++;
            remaining >>>= 1;
        }
        return String.join(",", runners);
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
}
