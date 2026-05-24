package com.autotest.reporting;

import com.autotest.model.*;
import com.autotest.reporting.listener.LoggingListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatNoException;

class LoggingListenerTest {

    private LoggingListener listener;

    @BeforeEach
    void setUp() {
        listener = new LoggingListener();
    }

    @Test
    void onTestStart_doesNotThrow() {
        TestCase tc = TestCase.builder().name("Login Test").steps(List.of()).build();
        assertThatNoException().isThrownBy(() -> listener.onTestStart(tc));
    }

    @Test
    void onStepPass_doesNotThrow() {
        StepResult result = passResult(1, "CLICK");
        assertThatNoException().isThrownBy(() -> listener.onStepPass(result));
    }

    @Test
    void onStepFail_withScreenshotAndStacktrace_doesNotThrow() {
        StepResult result = StepResult.builder()
                .stepNumber(2)
                .action("VERIFY_TEXT")
                .status(StepStatus.FAIL)
                .message("Text mismatch")
                .durationMs(123L)
                .screenshotPath("reports/screenshots/shot.png")
                .errorStacktrace("java.lang.AssertionError: ...\n\tat com.example.Test.run(Test.java:10)")
                .build();
        assertThatNoException().isThrownBy(() -> listener.onStepFail(result));
    }

    @Test
    void onStepSkip_doesNotThrow() {
        StepResult result = StepResult.builder()
                .stepNumber(3)
                .action("INPUT")
                .status(StepStatus.SKIP)
                .message("Skipped due to prior failure")
                .durationMs(0L)
                .build();
        assertThatNoException().isThrownBy(() -> listener.onStepSkip(result));
    }

    @Test
    void onTestFinish_passedResult_doesNotThrow() {
        TestCaseResult result = TestCaseResult.builder()
                .testCaseName("Login Test")
                .startTime(LocalDateTime.now().minusSeconds(5))
                .endTime(LocalDateTime.now())
                .totalDurationMs(5000L)
                .stepResults(List.of(passResult(1, "OPEN_URL"), passResult(2, "CLICK")))
                .build();
        assertThatNoException().isThrownBy(() -> listener.onTestFinish(result));
    }

    @Test
    void onTestFinish_failedResult_doesNotThrow() {
        StepResult failed = StepResult.builder()
                .stepNumber(1).action("CLICK").status(StepStatus.FAIL)
                .message("Element not found").durationMs(300L).build();

        TestCaseResult result = TestCaseResult.builder()
                .testCaseName("Failed Test")
                .startTime(LocalDateTime.now().minusSeconds(1))
                .endTime(LocalDateTime.now())
                .totalDurationMs(1000L)
                .stepResults(List.of(failed))
                .build();
        assertThatNoException().isThrownBy(() -> listener.onTestFinish(result));
    }

    private StepResult passResult(int step, String action) {
        return StepResult.builder()
                .stepNumber(step)
                .action(action)
                .status(StepStatus.PASS)
                .message("Passed")
                .durationMs(100L)
                .startTime(LocalDateTime.now())
                .endTime(LocalDateTime.now())
                .build();
    }
}
