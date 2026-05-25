package com.autotest.model;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class ExecutionSummary {

    private int           totalModules;
    private int           totalTestCases;
    private int           totalSteps;
    private int           passedTestCases;
    private int           failedTestCases;
    private int           passedSteps;
    private int           failedSteps;
    private int           skippedSteps;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private long          executionTimeMs;

    private Map<String, List<TestCaseResult>> moduleResults;

    public double getTestCasePassRate() {
        if (totalTestCases == 0) return 0.0;
        return (passedTestCases * 100.0) / totalTestCases;
    }

    public double getStepPassRate() {
        if (totalSteps == 0) return 0.0;
        return (passedSteps * 100.0) / totalSteps;
    }
}
