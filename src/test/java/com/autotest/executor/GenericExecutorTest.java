package com.autotest.executor;

import com.autotest.actions.ActionHandler;
import com.autotest.config.ReportConfig;
import com.autotest.driver.DriverManager;
import com.autotest.model.*;
import com.autotest.reporting.listener.ExecutionListener;
import com.autotest.reporting.service.ScreenshotService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GenericExecutorTest {

    @Mock private DriverManager    driverManager;
    @Mock private ScreenshotService screenshotService;
    @Mock private ExecutionListener listener;

    private ReportConfig reportConfig;
    private GenericExecutor executor;

    private final ActionHandler mockAction = new ActionHandler() {
        @Override public void execute(TestStep step) { /* no-op */ }
        @Override public String getActionType() { return "MOCK_ACTION"; }
    };

    @BeforeEach
    void setUp() {
        reportConfig = new ReportConfig();   // defaults: retryCount=0, stopOnFail=true
        executor = new GenericExecutor(
                List.of(mockAction),
                List.of(listener),
                driverManager,
                screenshotService,
                reportConfig
        );
    }

    // ─── Happy path ──────────────────────────────────────────────────────────

    @Test
    void execute_singleSuccessfulStep_returnsPassedResult() {
        TestCaseResult result = executor.execute(buildTestCase(step(1, "MOCK_ACTION")));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getTotalSteps()).isEqualTo(1);
        assertThat(result.getPassedSteps()).isEqualTo(1);
        assertThat(result.getFailedSteps()).isEqualTo(0);
        assertThat(result.getPassRate()).isEqualTo(100.0);
    }

    @Test
    void execute_multipleSuccessfulSteps_allPass() {
        TestCaseResult result = executor.execute(buildTestCase(
                step(1, "MOCK_ACTION"), step(2, "MOCK_ACTION"), step(3, "MOCK_ACTION")));

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getTotalSteps()).isEqualTo(3);
        assertThat(result.getPassedSteps()).isEqualTo(3);
    }

    // ─── Failure handling ────────────────────────────────────────────────────

    @Test
    void execute_unknownAction_failsWithMessage() {
        when(screenshotService.capture(anyString(), anyInt())).thenReturn(null);

        TestCaseResult result = executor.execute(buildTestCase(step(1, "NO_SUCH_ACTION")));

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getFailedSteps()).isEqualTo(1);
        assertThat(result.getStepResults().get(0).getStatus()).isEqualTo(StepStatus.FAIL);
        assertThat(result.getStepResults().get(0).getMessage()).contains("No handler registered");
    }

    @Test
    void execute_stopOnFail_skipsRemainingSteps() {
        reportConfig.setStopOnFail(true);
        when(screenshotService.capture(anyString(), anyInt())).thenReturn(null);

        ActionHandler failAction = new ActionHandler() {
            @Override public void execute(TestStep s) { throw new RuntimeException("boom"); }
            @Override public String getActionType() { return "FAIL_ACTION"; }
        };
        executor = new GenericExecutor(
                List.of(mockAction, failAction), List.of(listener),
                driverManager, screenshotService, reportConfig);

        TestCaseResult result = executor.execute(buildTestCase(
                step(1, "FAIL_ACTION"),
                step(2, "MOCK_ACTION"),
                step(3, "MOCK_ACTION")
        ));

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getTotalSteps()).isEqualTo(3);
        assertThat(result.getFailedSteps()).isEqualTo(1);
        assertThat(result.getSkippedSteps()).isEqualTo(2);
        assertThat(result.getStepResults().get(1).getStatus()).isEqualTo(StepStatus.SKIP);
    }

    @Test
    void execute_continueOnFail_doesNotSkipSteps() {
        reportConfig.setStopOnFail(false);
        when(screenshotService.capture(anyString(), anyInt())).thenReturn(null);

        ActionHandler failAction = new ActionHandler() {
            @Override public void execute(TestStep s) { throw new RuntimeException("boom"); }
            @Override public String getActionType() { return "FAIL_ACTION"; }
        };
        executor = new GenericExecutor(
                List.of(mockAction, failAction), List.of(listener),
                driverManager, screenshotService, reportConfig);

        TestCaseResult result = executor.execute(buildTestCase(
                step(1, "FAIL_ACTION"),
                step(2, "MOCK_ACTION")
        ));

        assertThat(result.getTotalSteps()).isEqualTo(2);
        assertThat(result.getFailedSteps()).isEqualTo(1);
        assertThat(result.getPassedSteps()).isEqualTo(1);
        assertThat(result.getSkippedSteps()).isEqualTo(0);
    }

    // ─── Observer / Listener events ───────────────────────────────────────────

    @Test
    void execute_firesAllLifecycleEvents() {
        executor.execute(buildTestCase(step(1, "MOCK_ACTION")));

        verify(listener).onTestStart(any(TestCase.class));
        verify(listener).onStepStart(any(TestStep.class));
        verify(listener).onStepPass(any(StepResult.class));
        verify(listener).onTestFinish(any(TestCaseResult.class));
        verify(listener, never()).onStepFail(any());
        verify(listener, never()).onStepSkip(any());
    }

    @Test
    void execute_onFail_firesFailEventAndCapturesScreenshot() {
        when(screenshotService.capture(anyString(), anyInt())).thenReturn("path/shot.png");

        executor.execute(buildTestCase(step(1, "NO_SUCH_ACTION")));

        verify(listener).onStepFail(any(StepResult.class));
        verify(screenshotService).capture(anyString(), eq(1));
    }

    @Test
    void execute_driverIsAlwaysQuitInFinally() {
        executor.execute(buildTestCase(step(1, "MOCK_ACTION")));
        verify(driverManager, times(1)).quitDriver();
    }

    @Test
    void execute_stepResult_hasCorrectStatus() {
        TestCaseResult result = executor.execute(buildTestCase(step(1, "MOCK_ACTION")));

        StepResult stepResult = result.getStepResults().get(0);
        assertThat(stepResult.getStatus()).isEqualTo(StepStatus.PASS);
        assertThat(stepResult.getStartTime()).isNotNull();
        assertThat(stepResult.getEndTime()).isNotNull();
        assertThat(stepResult.getDurationMs()).isGreaterThanOrEqualTo(0);
    }

    // ─── Retry ───────────────────────────────────────────────────────────────

    @Test
    void execute_withRetry_retriesOnFailure() {
        reportConfig.setRetryCount(2);   // 3 total attempts
        when(screenshotService.capture(anyString(), anyInt())).thenReturn(null);

        TestCaseResult result = executor.execute(buildTestCase(step(1, "NO_SUCH_ACTION")));

        assertThat(result.isSuccess()).isFalse();
        // Handler was never found, so retries also fail — step count is still 1
        assertThat(result.getTotalSteps()).isEqualTo(1);
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private TestCase buildTestCase(TestStep... steps) {
        return TestCase.builder().name("UnitTest").steps(List.of(steps)).build();
    }

    private TestStep step(int num, String action) {
        return TestStep.builder().stepNumber(num).action(action).description("test").build();
    }
}
