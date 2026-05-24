package com.autotest.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionResult {

    private String testCaseName;
    private boolean success;
    private String errorMessage;
    private long durationMs;

    @Builder.Default
    private List<StepResult> stepResults = Collections.emptyList();

    public long getPassedSteps() {
        return stepResults.stream().filter(StepResult::isSuccess).count();
    }

    public long getFailedSteps() {
        return stepResults.stream().filter(s -> !s.isSuccess()).count();
    }

    public int getTotalSteps() {
        return stepResults.size();
    }
}
