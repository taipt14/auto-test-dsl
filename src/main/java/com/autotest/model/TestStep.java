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

    // ── DSL fields (from Excel columns) ──────────────────────────────────────
    private String sheetName;
    private String tcId;
    private int    step;
    private String action;
    private String target;
    private String input;
    private String expected;
    private String assertion;
    private String description;

    // ── Runtime fields (set during execution) ────────────────────────────────
    private String     actual;
    private StepStatus status;
    private long       durationMs;
    private String     errorMessage;
    private String     screenshotPath;

    @Override
    public String toString() {
        return String.format("Step[%d|%s] action=%s target=%s input=%s expected=%s assertion=%s",
                step, tcId, action, target, input, expected, assertion);
    }
}
