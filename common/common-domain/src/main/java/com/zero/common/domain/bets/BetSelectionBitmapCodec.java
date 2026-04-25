package com.zero.common.domain.bets;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Utility for translating between display strings and bitmap masks stored in {@link com.zero.common.domain.BetSelection}.
 * Provides helpers for validation and bitmap aggregations used by fast-resulting flows. Updated to operate on 64-bit masks.
 */
public final class BetSelectionBitmapCodec {

    private BetSelectionBitmapCodec() {
    }

    public static List<Long> encode(BetTypeDefinition type,
                                    SelectionFormat format,
                                    String displayString) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(displayString, "displayString");

        ensureSupported(type, format);
        String trimmed = displayString.trim();
        return switch (type.storageKind()) {
            case UNION_MASK -> encodeUnion(type, format, trimmed);
            case POSITION_MASKS -> encodePosition(type, format, trimmed);
            case MULTI_LEG_UNION_MASK -> encodeMultiLeg(type, format, trimmed);
        };
    }

    public static String decode(BetTypeDefinition type,
                                SelectionFormat format,
                                List<Long> masks) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(masks, "masks");

        ensureSupported(type, format);
        return switch (type.storageKind()) {
            case UNION_MASK -> decodeUnion(format, masks);
            case POSITION_MASKS -> decodePosition(type, format, masks);
            case MULTI_LEG_UNION_MASK -> decodeMultiLeg(type, format, masks);
        };
    }

    public static void verify(BetTypeDefinition type,
                              SelectionFormat format,
                              List<Long> masks) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(masks, "masks");

        ensureSupported(type, format);
        switch (type.storageKind()) {
            case UNION_MASK -> verifyUnion(type, format, masks);
            case POSITION_MASKS -> verifyPosition(type, format, masks);
            case MULTI_LEG_UNION_MASK -> verifyMultiLeg(type, format, masks);
        }
    }

    public static long approximatedDividendBitmap(List<Long> masks) {
        return aggregateMasks(masks);
    }

    public static long approximatedInvestmentBitmap(List<Long> masks) {
        return aggregateMasks(masks);
    }

    private static long aggregateMasks(List<Long> masks) {
        long result = 0L;
        for (long mask : masks) {
            result |= mask;
        }
        return result;
    }

    private static List<Long> encodeUnion(BetTypeDefinition type,
                                          SelectionFormat format,
                                          String display) {
        return switch (format) {
            case SIMPLE, BOX -> List.of(maskFor(display));
            case BANKER -> encodeBankerSegments(display, '#').stream().map(BetSelectionBitmapCodec::maskFor).collect(Collectors.toList());
            case DOUBLE_BANKER -> encodeDoubleBanker(display).stream().map(BetSelectionBitmapCodec::maskFor).collect(Collectors.toList());
            case SYSTEM -> split(display, '/').stream().map(BetSelectionBitmapCodec::maskFor).collect(Collectors.toList());
        };
    }

    private static List<Long> encodePosition(BetTypeDefinition type,
                                             SelectionFormat format,
                                             String display) {
        int positions = type.positionCount();
        if (positions <= 0) {
            throw new IllegalArgumentException("Bet type " + type.code() + " does not define ordered positions");
        }

        List<Long> result = new ArrayList<>(positions);
        switch (format) {
            case SIMPLE -> {
                String[] tokens = display.split("-");
                if (tokens.length != positions) {
                    throw new IllegalArgumentException("Expected " + positions + " positions but got " + tokens.length);
                }
                for (String token : tokens) {
                    result.add(maskFor(token));
                }
            }
            case BOX -> {
                long mask = maskFor(display);
                for (int i = 0; i < positions; i++) {
                    result.add(mask);
                }
            }
            case BANKER -> {
                List<String> segments = split(display, '#');
                if (segments.size() < 2) {
                    throw new IllegalArgumentException("Banker selection must contain banker and rover segments");
                }
                result.add(maskFor(segments.get(0)));
                long roverMask = maskFor(segments.get(1));
                for (int i = 1; i < positions; i++) {
                    result.add(roverMask);
                }
            }
            case DOUBLE_BANKER -> {
                List<String> segments = split(display, '#');
                if (segments.size() < 3) {
                    throw new IllegalArgumentException("Double banker selection requires two banker segments and rovers");
                }
                result.add(maskFor(segments.get(0)));
                result.add(maskFor(segments.get(1)));
                long roverMask = maskFor(segments.get(2));
                for (int i = 2; i < positions; i++) {
                    result.add(roverMask);
                }
            }
            case SYSTEM -> {
                List<String> groups = split(display, '/');
                if (groups.size() != positions) {
                    throw new IllegalArgumentException("System selection must declare " + positions + " groups");
                }
                for (String group : groups) {
                    result.add(maskFor(group));
                }
            }
        }
        return result;
    }

    private static List<Long> encodeMultiLeg(BetTypeDefinition type,
                                             SelectionFormat format,
                                             String display) {
        List<String> legs = split(display, '/');
        if (type.legCount() > 0 && legs.size() != type.legCount()) {
            throw new IllegalArgumentException("Expected " + type.legCount() + " legs but got " + legs.size());
        }

        List<Long> result = new ArrayList<>();
        switch (format) {
            case SIMPLE, BOX, SYSTEM -> {
                for (String leg : legs) {
                    result.add(maskFor(leg));
                }
            }
            case BANKER -> {
                for (String leg : legs) {
                    List<String> segments = split(leg, '#');
                    if (segments.size() < 2) {
                        throw new IllegalArgumentException("Banker leg must contain banker and rover segments");
                    }
                    result.add(maskFor(segments.get(0)));
                    result.add(maskFor(segments.get(1)));
                }
            }
            case DOUBLE_BANKER -> throw new IllegalArgumentException("Double banker not supported for multi-leg storage");
        }
        return result;
    }

    private static String decodeUnion(SelectionFormat format, List<Long> masks) {
        return switch (format) {
            case SIMPLE, BOX -> maskToTokens(masks.get(0));
            case BANKER -> maskToTokens(masks.get(0)) + "#" + maskToTokens(masks.get(1));
            case DOUBLE_BANKER -> maskToTokens(masks.get(0)) + "#" + maskToTokens(masks.get(1)) + "#" + maskToTokens(masks.get(2));
            case SYSTEM -> masks.stream().map(BetSelectionBitmapCodec::maskToTokens).collect(Collectors.joining("/"));
        };
    }

    private static String decodePosition(BetTypeDefinition type,
                                         SelectionFormat format,
                                         List<Long> masks) {
        ensureMaskCount(masks, type.positionCount());
        return switch (format) {
            case SIMPLE -> masks.stream().map(BetSelectionBitmapCodec::maskToTokens).collect(Collectors.joining("-"));
            case BOX -> maskToTokens(masks.get(0));
            case BANKER -> maskToTokens(masks.get(0)) + "#" + maskToTokens(aggregateMasks(masks.subList(1, masks.size())));
            case DOUBLE_BANKER -> {
                long roverMask = aggregateMasks(masks.subList(2, masks.size()));
                yield maskToTokens(masks.get(0)) + "#" + maskToTokens(masks.get(1)) + "#" + maskToTokens(roverMask);
            }
            case SYSTEM -> masks.stream().map(BetSelectionBitmapCodec::maskToTokens).collect(Collectors.joining("/"));
        };
    }

    private static String decodeMultiLeg(BetTypeDefinition type,
                                         SelectionFormat format,
                                         List<Long> masks) {
        int legCount = type.legCount() > 0 ? type.legCount() : inferLegCount(format, masks);
        return switch (format) {
            case SIMPLE, BOX, SYSTEM -> masks.stream().map(BetSelectionBitmapCodec::maskToTokens).collect(Collectors.joining("/"));
            case BANKER -> {
                if (masks.size() % 2 != 0) {
                    throw new IllegalArgumentException("Banker multi-leg masks must be pairs");
                }
                StringBuilder builder = new StringBuilder();
                for (int leg = 0; leg < legCount; leg++) {
                    int index = leg * 2;
                    if (builder.length() > 0) {
                        builder.append('/');
                    }
                    builder.append(maskToTokens(masks.get(index)))
                           .append('#')
                           .append(maskToTokens(masks.get(index + 1)));
                }
                yield builder.toString();
            }
            case DOUBLE_BANKER -> throw new IllegalArgumentException("Double banker not supported for multi-leg storage");
        };
    }

    private static int inferLegCount(SelectionFormat format, List<Long> masks) {
        if (format == SelectionFormat.BANKER) {
            return masks.size() / 2;
        }
        return masks.size();
    }

    private static void verifyUnion(BetTypeDefinition type,
                                    SelectionFormat format,
                                    List<Long> masks) {
        switch (format) {
            case SIMPLE -> {
                ensureMaskCount(masks, 1);
                if (type == BetTypeDefinition.WIN || type == BetTypeDefinition.PLA) {
                    ensureAtLeastSelectionCount(masks.get(0), type.selectionSetSize());
                } else {
                    ensureSelectionCount(masks.get(0), type.selectionSetSize());
                }
            }
            case BOX -> {
                ensureMaskCount(masks, 1);
                ensureAtLeastSelectionCount(masks.get(0), type.selectionSetSize());
            }
            case BANKER -> {
                ensureMaskCountAtLeast(masks, 2);
                ensureNonZero(masks.get(0), "Banker mask must not be empty");
                ensureNonZero(masks.get(1), "Rover mask must not be empty");
            }
            case DOUBLE_BANKER -> {
                ensureMaskCountAtLeast(masks, 3);
                ensureNonZero(masks.get(0), "Primary banker mask must not be empty");
                ensureNonZero(masks.get(1), "Secondary banker mask must not be empty");
                ensureNonZero(masks.get(2), "Rover mask must not be empty");
            }
            case SYSTEM -> masks.forEach(mask -> ensureNonZero(mask, "System group mask must not be empty"));
        }
    }

    private static void verifyPosition(BetTypeDefinition type,
                                       SelectionFormat format,
                                       List<Long> masks) {
        ensureMaskCount(masks, type.positionCount());
        switch (format) {
            case SIMPLE -> masks.forEach(mask -> ensureSelectionCount(mask, 1));
            case BOX -> {
                long reference = masks.get(0);
                ensureAtLeastSelectionCount(reference, type.selectionSetSize() == 0 ? 1 : type.selectionSetSize());
                for (long mask : masks) {
                    if (mask != reference) {
                        throw new IllegalArgumentException("All position masks must match for BOX format");
                    }
                }
            }
            case BANKER -> {
                ensureNonZero(masks.get(0), "Banker position mask must not be empty");
                long roverMask = masks.get(1);
                ensureNonZero(roverMask, "Rover position mask must not be empty");
            }
            case DOUBLE_BANKER -> {
                ensureNonZero(masks.get(0), "Primary banker position mask must not be empty");
                ensureNonZero(masks.get(1), "Secondary banker position mask must not be empty");
                long roverMask = masks.get(2);
                ensureNonZero(roverMask, "Rover position mask must not be empty");
            }
            case SYSTEM -> masks.forEach(mask -> ensureNonZero(mask, "System position mask must not be empty"));
        }
    }

    private static void verifyMultiLeg(BetTypeDefinition type,
                                       SelectionFormat format,
                                       List<Long> masks) {
        int legCount = type.legCount() > 0 ? type.legCount() : inferLegCount(format, masks);
        switch (format) {
            case SIMPLE, BOX, SYSTEM -> {
                ensureMaskCount(masks, legCount);
                for (long mask : masks) {
                    ensureNonZero(mask, "Leg mask must not be empty");
                    int required = type.legSelectionSize();
                    if (required > 0) {
                        ensureAtLeastSelectionCount(mask, required);
                    }
                }
            }
            case BANKER -> {
                ensureMaskCount(masks, legCount * 2);
                for (int index = 0; index < masks.size(); index += 2) {
                    ensureNonZero(masks.get(index), "Leg banker mask must not be empty");
                    ensureNonZero(masks.get(index + 1), "Leg rover mask must not be empty");
                }
            }
            case DOUBLE_BANKER -> throw new IllegalArgumentException("Double banker not supported for multi-leg storage");
        }
    }

    private static List<String> encodeBankerSegments(String display, char delimiter) {
        List<String> segments = split(display, delimiter);
        if (segments.size() < 2) {
            throw new IllegalArgumentException("Expected banker and rover segments");
        }
        return segments;
    }

    private static List<String> encodeDoubleBanker(String display) {
        List<String> segments = split(display, '#');
        if (segments.size() < 3) {
            throw new IllegalArgumentException("Double banker selection requires two banker segments and rovers");
        }
        return segments;
    }

    private static List<String> split(String value, char delimiter) {
        return split(value, String.valueOf(delimiter));
    }

    private static List<String> split(String value, String delimiter) {
        String[] parts = value.split(java.util.regex.Pattern.quote(delimiter));
        List<String> result = new ArrayList<>(parts.length);
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private static long maskFor(String group) {
        List<String> tokens = split(group, '-');
        if (tokens.isEmpty()) {
            throw new IllegalArgumentException("Selection group cannot be empty");
        }
        long mask = 0L;
        for (String token : tokens) {
            int runner = Integer.parseInt(token);
            if (runner < 1 || runner > 64) {
                throw new IllegalArgumentException("Runner numbers must be between 1 and 64 inclusive");
            }
            mask |= 1L << (runner - 1);
        }
        return mask;
    }

    private static String maskToTokens(long mask) {
        if (mask == 0) {
            return "";
        }
        List<String> runners = new ArrayList<>();
        long unsigned = mask;
        int index = 1;
        while (unsigned != 0) {
            if ((unsigned & 1L) == 1L) {
                runners.add(Integer.toString(index));
            }
            unsigned >>>= 1;
            index++;
        }
        return String.join("-", runners);
    }

    private static void ensureSupported(BetTypeDefinition type, SelectionFormat format) {
        if (!type.supports(format)) {
            throw new IllegalArgumentException("Bet type " + type.code() + " does not support format " + format);
        }
    }

    private static void ensureMaskCount(List<Long> masks, int expected) {
        if (masks.size() != expected) {
            throw new IllegalArgumentException("Expected " + expected + " masks but got " + masks.size());
        }
    }

    private static void ensureMaskCountAtLeast(List<Long> masks, int minimum) {
        if (masks.size() < minimum) {
            throw new IllegalArgumentException("Expected at least " + minimum + " masks but got " + masks.size());
        }
    }

    private static void ensureSelectionCount(long mask, int expected) {
        if (expected > 0 && Long.bitCount(mask) != expected) {
            throw new IllegalArgumentException("Expected selection count=" + expected + " but was " + Long.bitCount(mask));
        }
    }

    private static void ensureAtLeastSelectionCount(long mask, int expected) {
        if (expected > 0 && Long.bitCount(mask) < expected) {
            throw new IllegalArgumentException("Expected at least " + expected + " selections but was " + Long.bitCount(mask));
        }
    }

    private static void ensureNonZero(long mask, String message) {
        if (mask == 0) {
            throw new IllegalArgumentException(message);
        }
    }
}
