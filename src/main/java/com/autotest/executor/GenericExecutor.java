package com.autotest.executor;

import com.autotest.actions.ActionHandler;
import com.autotest.config.ReportConfig;
import com.autotest.driver.DriverManager;
import com.autotest.exception.ActionExecutionException;
import com.autotest.model.*;
import com.autotest.reporting.listener.ExecutionListener;
import com.autotest.reporting.service.ScreenshotService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Generic test executor that:
 * 1. Dispatches each DSL step to the matching {@link ActionHandler} (Strategy Pattern).
 * 2. Fires {@link ExecutionListener} events at each lifecycle point (Observer Pattern).
 * 3. Supports per-step retry via {@link ReportConfig#getRetryCount()}.
 * 4. Supports stop-on-fail or continue via {@link ReportConfig#isStopOnFail()}.
 *
 * To add a new action: implement ActionHandler and annotate with @Component — zero changes here.
 * To add a new observer: implement ExecutionListener and annotate with @Component — zero changes here.
 */
@Slf4j
@Component
public class GenericExecutor implements TestExecutor {

    private final Map<String, ActionHandler> actionHandlerMap;
    private final List<ExecutionListener>    listeners;
    private final DriverManager              driverManager;
    private final ScreenshotService          screenshotService;
    private final ReportConfig               reportConfig;

    public GenericExecutor(List<ActionHandler> handlers,
                           List<ExecutionListener> listeners,
                           DriverManager driverManager,
                           ScreenshotService screenshotService,
                           ReportConfig reportConfig) {

        this.listeners        = listeners;
        this.driverManager    = driverManager;
        this.screenshotService = screenshotService;
        this.reportConfig     = reportConfig;

        this.actionHandlerMap = handlers.stream().collect(
                Collectors.toMap(
                        h -> h.getActionType().toUpperCase(),
                        Function.identity(),
                        (a, b) -> {
                            log.warn("Duplicate handler for '{}', keeping {}", b.getActionType(), b.getClass().getSimpleName());
                            return b;
                        }
                )
        );
        log.info("GenericExecutor ready — {} actions: {}, {} listeners: {}",
                actionHandlerMap.size(), actionHandlerMap.keySet(),
                listeners.size(), listeners.stream().map(l -> l.getClass().getSimpleName()).toList());
    }

    // ─── Main execute ─────────────────────────────────────────────────────────

    @Override
    public TestCaseResult execute(TestCase testCase) {
        fireTestStart(testCase);

        LocalDateTime testStart   = LocalDateTime.now();
        List<StepResult> results  = new ArrayList<>();
        boolean          hasFailed = false;

        try {
            for (TestStep step : testCase.getSteps()) {

                if (hasFailed && reportConfig.isStopOnFail()) {
                    StepResult skipped = buildSkippedResult(step);
                    results.add(skipped);
                    fireStepSkip(skipped);
                    continue;
                }

                StepResult stepResult = executeStepWithRetry(step, testCase.getName());
                results.add(stepResult);

                if (!stepResult.isSuccess()) {
                    hasFailed = true;
                }
            }
        } finally {
            driverManager.quitDriver();
        }

        LocalDateTime testEnd = LocalDateTime.now();
        TestCaseResult testCaseResult = TestCaseResult.builder()
                .testCaseName(testCase.getName())
                .startTime(testStart)
                .endTime(testEnd)
                .totalDurationMs(Duration.between(testStart, testEnd).toMillis())
                .stepResults(results)
                .build();

        fireTestFinish(testCaseResult);
        return testCaseResult;
    }

    // ─── Step execution + retry ───────────────────────────────────────────────

    private StepResult executeStepWithRetry(TestStep step, String testCaseName) {
        fireStepStart(step);

        int maxRetries    = reportConfig.getRetryCount();
        Throwable lastErr = null;
        LocalDateTime stepStart = LocalDateTime.now();

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            if (attempt > 0) {
                log.info("    ↺  Retry {}/{} — Step {} [{}]",
                        attempt, maxRetries, step.getStepNumber(), step.getAction());
                sleepSilently(1_000);
            }
            try {
                resolveHandler(step.getAction()).execute(step);

                LocalDateTime end = LocalDateTime.now();
                StepResult result = StepResult.builder()
                        .stepNumber(step.getStepNumber())
                        .action(step.getAction())
                        .target(step.getTarget())
                        .value(step.getValue())
                        .status(StepStatus.PASS)
                        .message("Step passed successfully")
                        .startTime(stepStart)
                        .endTime(end)
                        .durationMs(Duration.between(stepStart, end).toMillis())
                        .build();

                fireStepPass(result);
                return result;

            } catch (Exception e) {
                lastErr = e;
            }
        }

        // All attempts exhausted → FAIL
        LocalDateTime end           = LocalDateTime.now();
        String screenshotPath       = screenshotService.capture(testCaseName, step.getStepNumber());

        StepResult failResult = StepResult.builder()
                .stepNumber(step.getStepNumber())
                .action(step.getAction())
                .target(step.getTarget())
                .value(step.getValue())
                .status(StepStatus.FAIL)
                .message(lastErr.getMessage())
                .startTime(stepStart)
                .endTime(end)
                .durationMs(Duration.between(stepStart, end).toMillis())
                .screenshotPath(screenshotPath)
                .errorStacktrace(toStackTrace(lastErr))
                .build();

        fireStepFail(failResult);
        return failResult;
    }

    // ─── Action resolution ────────────────────────────────────────────────────

    private ActionHandler resolveHandler(String actionType) {
        ActionHandler handler = actionHandlerMap.get(actionType.toUpperCase());
        if (handler == null) {
            throw new ActionExecutionException(
                    "No handler registered for action type: '" + actionType + "'. " +
                    "Available: " + actionHandlerMap.keySet());
        }
        return handler;
    }

    // ─── Event firing (Observer pattern) ─────────────────────────────────────

    private void fireTestStart(TestCase tc) {
        listeners.forEach(l -> safeFireEvent("onTestStart", () -> l.onTestStart(tc)));
    }

    private void fireTestFinish(TestCaseResult r) {
        listeners.forEach(l -> safeFireEvent("onTestFinish", () -> l.onTestFinish(r)));
    }

    private void fireStepStart(TestStep step) {
        listeners.forEach(l -> safeFireEvent("onStepStart", () -> l.onStepStart(step)));
    }

    private void fireStepPass(StepResult r) {
        listeners.forEach(l -> safeFireEvent("onStepPass", () -> l.onStepPass(r)));
    }

    private void fireStepFail(StepResult r) {
        listeners.forEach(l -> safeFireEvent("onStepFail", () -> l.onStepFail(r)));
    }

    private void fireStepSkip(StepResult r) {
        listeners.forEach(l -> safeFireEvent("onStepSkip", () -> l.onStepSkip(r)));
    }

    private void safeFireEvent(String eventName, Runnable action) {
        try {
            action.run();
        } catch (Exception e) {
            log.warn("Listener error on '{}': {}", eventName, e.getMessage());
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private StepResult buildSkippedResult(TestStep step) {
        LocalDateTime now = LocalDateTime.now();
        return StepResult.builder()
                .stepNumber(step.getStepNumber())
                .action(step.getAction())
                .target(step.getTarget())
                .value(step.getValue())
                .status(StepStatus.SKIP)
                .message("Skipped due to prior step failure")
                .startTime(now)
                .endTime(now)
                .durationMs(0L)
                .build();
    }

    private String toStackTrace(Throwable t) {
        if (t == null) return null;
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        return sw.toString();
    }

    private void sleepSilently(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
