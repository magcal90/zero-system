package com.zero.common.domain;

import com.zero.common.domain.bets.CanonicalSelectionRef;
import com.zero.common.domain.bets.SelectionFormat;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.stream.Collectors;

/**
 * Helper that extracts a canonical integer selection index from a bet selection.
 * Prefer metadata hints (runner/selection/position), falling back to bitmask decoding.
 */
public final class SelectionIndexResolver {

    private static final List<String> METADATA_KEYS = List.of("runner", "selection", "position");
    private static final List<String> METADATA_SELECTION_KEY_HINTS = List.of("selectionKey", "selection_key", "combination");

    private SelectionIndexResolver() {
    }

    public static OptionalInt resolve(BetSelection selection) {
        if (selection == null) {
            return OptionalInt.empty();
        }
        OptionalInt fromMetadata = resolveFromMetadata(selection.metadata());
        if (fromMetadata.isPresent()) {
            return fromMetadata;
        }
        return resolveFromMasks(selection.placeMasks(), selection.selectionFormat());
    }

    public static OptionalInt resolveSelectionKey(String selectionKey) {
        if (selectionKey == null || selectionKey.isBlank()) {
            return OptionalInt.empty();
        }
        String normalized = selectionKey.trim().toUpperCase(java.util.Locale.ROOT);
        int separator = normalized.indexOf(':');
        if (separator >= 0 && separator < normalized.length() - 1) {
            String suffix = normalized.substring(separator + 1);
            if (suffix.chars().allMatch(Character::isDigit)) {
                return OptionalInt.of(Integer.parseInt(suffix));
            }
        }
        try {
            return OptionalInt.of(Integer.parseInt(normalized));
        } catch (NumberFormatException ignored) {
            // Fall through to canonical mask encoding.
        }
        return CanonicalSelectionRef.fromSelectionKey(normalized)
                .map(SelectionIndexResolver::resolveCanonicalSelectionRef)
                .orElse(OptionalInt.empty());
    }

    private static OptionalInt resolveCanonicalSelectionRef(CanonicalSelectionRef selectionRef) {
        if (selectionRef == null) {
            return OptionalInt.empty();
        }
        if (!selectionRef.ordered()
                && selectionRef.selectionMask2() == 0L
                && selectionRef.selectionMask3() == 0L
                && selectionRef.selectionMask4() == 0L
                && Long.bitCount(selectionRef.selectionMask1()) == 1) {
            return OptionalInt.of(Long.numberOfTrailingZeros(selectionRef.selectionMask1()) + 1);
        }
        String canonical = "SELREF:%d:%d:%d:%d:%s".formatted(
                selectionRef.selectionMask1(),
                selectionRef.selectionMask2(),
                selectionRef.selectionMask3(),
                selectionRef.selectionMask4(),
                selectionRef.ordered() ? "O" : "U"
        );
        return OptionalInt.of(stablePositiveHash(canonical));
    }

    public static OptionalInt resolveFromMasks(List<Long> masks, SelectionFormat format) {
        if (masks == null || masks.isEmpty()) {
            return OptionalInt.empty();
        }
        if (format == SelectionFormat.SIMPLE) {
            Long first = masks.getFirst();
            if (first == null || first == 0L) {
                return OptionalInt.empty();
            }
            if (Long.bitCount(first) == 1) {
                return OptionalInt.of(Long.numberOfTrailingZeros(first) + 1);
            }
        }
        String canonical = format + ":" + masks.stream()
                .map(mask -> mask == null ? "null" : Long.toUnsignedString(mask, 16))
                .collect(Collectors.joining(","));
        return OptionalInt.of(stablePositiveHash(canonical));
    }

    private static OptionalInt resolveFromMetadata(Map<String, String> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return OptionalInt.empty();
        }
        for (String key : METADATA_KEYS) {
            String value = metadata.get(key);
            if (value == null || value.isBlank()) {
                continue;
            }
            try {
                int parsed = Integer.parseInt(value);
                if (parsed > 0) {
                    return OptionalInt.of(parsed);
                }
            } catch (NumberFormatException ignored) {
                // Continue resolving using other hints or masks.
            }
        }
        for (String key : METADATA_SELECTION_KEY_HINTS) {
            String value = metadata.get(key);
            if (value == null || value.isBlank()) {
                continue;
            }
            return OptionalInt.of(stablePositiveHash(value));
        }
        return OptionalInt.empty();
    }

    private static int stablePositiveHash(String value) {
        int hashed = value.hashCode();
        if (hashed == Integer.MIN_VALUE) {
            return 1;
        }
        int positive = Math.abs(hashed);
        return positive == 0 ? 1 : positive;
    }
}
