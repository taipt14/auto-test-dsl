package com.autotest.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TestCaseResult {

    private String        tcId;
    private String        moduleName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private long          totalDurationMs;

    @Builder.Default
    private List<StepResult> stepResults = Collections.emptyList();

    public long getTotalSteps()   { return stepResults.size(); }

    public long getPassedSteps() {
        return stepResults.stream().filter(r -> r.getStatus() == StepStatus.PASS).count();
    }

    public long getFailedSteps() {
        return stepResults.stream().filter(r -> r.getStatus() == StepStatus.FAIL).count();
    }

    public long getSkippedSteps() {
        return stepResults.stream().filter(r -> r.getStatus() == StepStatus.SKIP).count();
    }

    public boolean isSuccess() {
        return getFailedSteps() == 0 && getTotalSteps() > 0;
    }

    public double getPassRate() {
        if (getTotalSteps() == 0) return 0.0;
        return (getPassedSteps() * 100.0) / getTotalSteps();
    }
}
