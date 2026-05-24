package com.autotest.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StepResult {

    private int stepNumber;
    private String action;
    private String target;
    private String value;
    private StepStatus status;
    private String message;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private long durationMs;
    private String screenshotPath;
    private String errorStacktrace;

    public boolean isSuccess() {
        return StepStatus.PASS.equals(status);
    }
}
