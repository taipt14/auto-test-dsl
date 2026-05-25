package com.autotest.model;

import java.util.Arrays;

public enum AssertionType {
    EQUALS,
    NOT_EQUALS,
    CONTAINS,
    STARTS_WITH,
    ENDS_WITH,
    GREATER_THAN,
    LESS_THAN;

    public static AssertionType fromString(String value) {
        if (value == null || value.isBlank()) return CONTAINS;
        return Arrays.stream(values())
                .filter(a -> a.name().equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElse(CONTAINS);
    }
}
