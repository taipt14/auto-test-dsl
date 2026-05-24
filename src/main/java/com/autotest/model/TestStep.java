package com.autotest.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestStep {

    private int stepNumber;
    private String action;
    private String target;
    private String value;
    private String description;

    @Override
    public String toString() {
        return String.format("Step[%d] action=%s, target=%s, value=%s",
                stepNumber, action, target, value);
    }
}
