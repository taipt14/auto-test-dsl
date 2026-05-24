package com.autotest.model;

import java.util.Arrays;

public enum ActionType {
    OPEN_URL,
    CLICK,
    INPUT,
    VERIFY_TEXT,
    WAIT,
    SCREENSHOT;

    public static ActionType fromString(String value) {
        return Arrays.stream(values())
                .filter(a -> a.name().equalsIgnoreCase(value.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown action type: '" + value + "'. Supported: " + Arrays.toString(values())));
    }
}
