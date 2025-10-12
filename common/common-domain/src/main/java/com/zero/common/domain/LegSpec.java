package com.zero.common.domain;

import java.util.List;
import java.util.Objects;

/**
 * Describes a single leg configuration inside a bet type specification.
 */
public final class LegSpec {

    private final String name;
    private final int selectionsRequired;
    private final boolean ordered;
    private final List<String> allowedSelectionMethods;

    public LegSpec(String name, int selectionsRequired, boolean ordered, List<String> allowedSelectionMethods) {
        this.name = Objects.requireNonNull(name, "name");
        this.selectionsRequired = selectionsRequired;
        this.ordered = ordered;
        this.allowedSelectionMethods = List.copyOf(Objects.requireNonNull(allowedSelectionMethods, "allowedSelectionMethods"));
    }

    public String name() {
        return name;
    }

    public int selectionsRequired() {
        return selectionsRequired;
    }

    public boolean ordered() {
        return ordered;
    }

    public List<String> allowedSelectionMethods() {
        return allowedSelectionMethods;
    }
}
