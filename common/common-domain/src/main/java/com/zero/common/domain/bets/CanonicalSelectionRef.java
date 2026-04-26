package com.zero.common.domain.bets;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Numeric canonical identity for an expanded pool selection.
 */
public record CanonicalSelectionRef(long selectionMask1,
                                    long selectionMask2,
                                    long selectionMask3,
                                    long selectionMask4,
                                    boolean ordered) {

    public CanonicalSelectionRef {
        if (selectionMask1 < 0 || selectionMask2 < 0 || selectionMask3 < 0 || selectionMask4 < 0) {
            throw new IllegalArgumentException("selection masks must be >= 0");
        }
        if (selectionMask1 == 0 && selectionMask2 == 0 && selectionMask3 == 0 && selectionMask4 == 0) {
            throw new IllegalArgumentException("at least one selection mask is required");
        }
    }

    public static CanonicalSelectionRef unordered(List<Long> masks) {
        long union = 0L;
        if (masks != null) {
            for (Long mask : masks) {
                if (mask != null) {
                    union |= mask;
                }
            }
        }
        return new CanonicalSelectionRef(union, 0L, 0L, 0L, false);
    }

    public static CanonicalSelectionRef ordered(List<Long> masks) {
        if (masks == null || masks.isEmpty()) {
            throw new IllegalArgumentException("ordered selection requires at least one mask");
        }
        if (masks.size() > 4) {
            throw new IllegalArgumentException("ordered selection supports up to four masks");
        }
        long[] normalized = new long[] {0L, 0L, 0L, 0L};
        for (int i = 0; i < masks.size(); i++) {
            Long mask = masks.get(i);
            normalized[i] = mask == null ? 0L : mask;
        }
        return new CanonicalSelectionRef(normalized[0], normalized[1], normalized[2], normalized[3], true);
    }

    public static Optional<CanonicalSelectionRef> fromSelectionKey(String selectionKey) {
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

    public List<Long> masks() {
        List<Long> masks = new ArrayList<>(4);
        masks.add(selectionMask1);
        if (selectionMask2 != 0L || selectionMask3 != 0L || selectionMask4 != 0L) {
            masks.add(selectionMask2);
        }
        if (selectionMask3 != 0L || selectionMask4 != 0L) {
            masks.add(selectionMask3);
        }
        if (selectionMask4 != 0L) {
            masks.add(selectionMask4);
        }
        return List.copyOf(masks);
    }

    public String display() {
        if (ordered) {
            return displayOrdered();
        }
        return displayUnordered(selectionMask1);
    }

    private String displayOrdered() {
        return masks().stream()
                .map(CanonicalSelectionRef::displayUnordered)
                .reduce((left, right) -> left + "-" + right)
                .orElse("");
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
