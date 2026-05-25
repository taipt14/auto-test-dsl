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

    private String        tcId;
    private String        moduleName;
    private int           stepNumber;
    private String        action;
    private String        target;
    private String        input;
    private String        expected;
    private String        actual;
    private String        assertionType;
    private StepStatus    status;
    private String        errorMessage;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private long          durationMs;
    private String        screenshotPath;
    private String        description;

    public boolean isSuccess() {
        return StepStatus.PASS.equals(status);
    }
}
