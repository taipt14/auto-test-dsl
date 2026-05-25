package com.autotest.executor;

import com.autotest.actions.ActionHandler;
import com.autotest.config.ReportConfig;
import com.autotest.context.ExecutionContext;
import com.autotest.driver.DriverManager;
import com.autotest.model.*;
import com.autotest.reporting.listener.ExecutionListener;
import com.autotest.reporting.service.ScreenshotService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Drives the full execution lifecycle:
 *   Workbook → Module loop → TestCase loop → Step loop
 *
 * Strategy pattern  : each DSL action dispatches to a registered {@link ActionHandler}.
 * Observer pattern  : {@link ExecutionListener} hooks fire at every lifecycle point.
 * Retry support     : configurable per-step retry via {@link ReportConfig#getRetryCount()}.
 * Stop-on-fail      : when enabled, remaining steps in the TC are marked SKIP.
 *
 * Adding a new action: implement ActionHandler + @Component — no changes needed here.
 * Adding a new listener: implement ExecutionListener + @Component — no changes needed here.
 */
@Slf4j
@Component
public class GenericExecutor implements TestExecutor {

    private final Map<String, ActionHandler> actionHandlers;
    private final List<ExecutionListener>    listeners;
    private final DriverManager              driverManager;
    private final ScreenshotService          screenshotService;
    private final ReportConfig               config;

    @Autowired
    public GenericExecutor(List<ActionHandler> handlers,
                           List<ExecutionListener> listeners,
                           DriverManager driverManager,
                           ScreenshotService screenshotService,
                           ReportConfig config) {
        this.listeners        = listeners;
        this.driverManager    = driverManager;
        this.screenshotService = screenshotService;
        this.config           = config;
        this.actionHandlers   = handlers.stream().collect(
                Collectors.toMap(
                        h -> h.getActionType().toUpperCase(),
                        h -> h,
                        (a, b) -> { log.warn("Duplicate handler for '{}', keeping {}", b.getActionType(), b.getClass().getSimpleName()); return b; }
                )
        );
        log.info("GenericExecutor ready — {} actions: {}, {} listeners: {}",
                actionHandlers.size(), actionHandlers.keySet(),
                listeners.size(), listeners.stream().map(l -> l.getClass().getSimpleName()).toList());
    }

    // ─── Main entry point ────────────────────────────────────────────────────

    @Override
    public ExecutionSummary executeAll(Map<String, Map<String, List<TestStep>>> workbook,
                                       ExecutionContext context) {
        LocalDateTime start   = LocalDateTime.now();
        long          startMs = System.currentTimeMillis();

        // Allow Config sheet to override browser/headless before driver is created
        applyDriverConfig(context);

        Map<String, List<TestCaseResult>> moduleResults = new LinkedHashMap<>();
        int totalTc = 0, passedTc = 0, failedTc = 0;
        int totalSteps = 0, passedSteps = 0, failedSteps = 0, skippedSteps = 0;

        try {
            for (Map.Entry<String, Map<String, List<TestStep>>> entry : workbook.entrySet()) {
                String                      moduleName = entry.getKey();
                Map<String, List<TestStep>> testCases  = entry.getValue();

                fire(l -> l.onModuleStart(moduleName));
                List<TestCaseResult> results = new ArrayList<>();

                for (Map.Entry<String, List<TestStep>> tcEntry : testCases.entrySet()) {
                    TestCase tc = TestCase.builder()
                            .tcId(tcEntry.getKey())
                            .moduleName(moduleName)
                            .steps(tcEntry.getValue())
                            .build();

                    TestCaseResult result = executeTestCase(tc, context);
                    results.add(result);

                    totalTc++;
                    if (result.isSuccess()) passedTc++; else failedTc++;
                    totalSteps    += (int) result.getTotalSteps();
                    passedSteps   += (int) result.getPassedSteps();
                    failedSteps   += (int) result.getFailedSteps();
                    skippedSteps  += (int) result.getSkippedSteps();
                }

                moduleResults.put(moduleName, results);
                fire(l -> l.onModuleFinish(moduleName, results));
            }
        } finally {
            driverManager.quitDriver();
        }

        ExecutionSummary summary = ExecutionSummary.builder()
                .totalModules(moduleResults.size())
                .totalTestCases(totalTc)
                .totalSteps(totalSteps)
                .passedTestCases(passedTc)
                .failedTestCases(failedTc)
                .passedSteps(passedSteps)
                .failedSteps(failedSteps)
                .skippedSteps(skippedSteps)
                .startTime(start)
                .endTime(LocalDateTime.now())
                .executionTimeMs(System.currentTimeMillis() - startMs)
                .moduleResults(moduleResults)
                .build();

        fire(l -> l.onExecutionComplete(summary));
        return summary;
    }

    // ─── TestCase execution ──────────────────────────────────────────────────

    private TestCaseResult executeTestCase(TestCase tc, ExecutionContext context) {
        LocalDateTime tcStart   = LocalDateTime.now();
        long          tcStartMs = System.currentTimeMillis();
        boolean       stopped   = false;

        fire(l -> l.onTestCaseStart(tc));
        List<StepResult> stepResults = new ArrayList<>();

        for (TestStep step : tc.getSteps()) {
            if (stopped) {
                StepResult skipped = skippedResult(step, tc);
                stepResults.add(skipped);
                fire(l -> l.onStepSkip(skipped));
                continue;
            }

            StepResult result = executeStepWithRetry(step, tc, context);
            stepResults.add(result);

            if (result.getStatus() == StepStatus.FAIL && config.isStopOnFail()) {
                stopped = true;
            }
        }

        TestCaseResult tcResult = TestCaseResult.builder()
                .tcId(tc.getTcId())
                .moduleName(tc.getModuleName())
                .startTime(tcStart)
                .endTime(LocalDateTime.now())
                .totalDurationMs(System.currentTimeMillis() - tcStartMs)
                .stepResults(stepResults)
                .build();

        fire(l -> l.onTestCaseFinish(tcResult));
        return tcResult;
    }

    // ─── Step execution + retry ──────────────────────────────────────────────

    private StepResult executeStepWithRetry(TestStep step, TestCase tc, ExecutionContext context) {
        int maxAttempts = Math.max(1, config.getRetryCount() + 1);
        StepResult last = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            if (attempt > 1) {
                log.info("  ↺ Retry {}/{} — Step {} [{}] in {}::{}",
                        attempt - 1, config.getRetryCount(),
                        step.getStep(), step.getAction(), tc.getModuleName(), tc.getTcId());
                sleepSilently(1_000);
            }
            last = executeStep(step, tc, context);
            if (last.getStatus() == StepStatus.PASS) break;
        }
        return last;
    }

    private StepResult executeStep(TestStep step, TestCase tc, ExecutionContext context) {
        LocalDateTime stepStart   = LocalDateTime.now();
        long          stepStartMs = System.currentTimeMillis();

        fire(l -> l.onStepStart(resolveStepForDisplay(step, context)));

        String        key     = step.getAction() != null ? step.getAction().toUpperCase() : "";
        ActionHandler handler = actionHandlers.get(key);

        if (handler == null) {
            StepResult fail = buildResult(step, tc, StepStatus.FAIL,
                    "No handler registered for action: '" + key + "'. Available: " + actionHandlers.keySet(),
                    null, stepStart, System.currentTimeMillis() - stepStartMs);
            fire(l -> l.onStepFail(fail));
            return fail;
        }

        try {
            handler.execute(step, context);

            StepResult pass = buildResult(step, tc, StepStatus.PASS, null,
                    step.getScreenshotPath(), stepStart, System.currentTimeMillis() - stepStartMs);
            fire(l -> l.onStepPass(pass));
            return pass;

        } catch (Exception e) {
            String shot = null;
            try { shot = screenshotService.capture(tc.getTcId(), step.getStep()); }
            catch (Exception se) { log.warn("Screenshot failed: {}", se.getMessage()); }

            StepResult fail = buildResult(step, tc, StepStatus.FAIL,
                    e.getMessage(), shot, stepStart, System.currentTimeMillis() - stepStartMs);
            fire(l -> l.onStepFail(fail));
            return fail;
        }
    }

    // ─── Builder helpers ─────────────────────────────────────────────────────

    private StepResult buildResult(TestStep step, TestCase tc,
                                   StepStatus status, String errorMessage,
                                   String screenshotPath,
                                   LocalDateTime start, long durationMs) {
        return StepResult.builder()
                .tcId(tc.getTcId())
                .moduleName(tc.getModuleName())
                .stepNumber(step.getStep())
                .action(step.getAction())
                .target(step.getTarget())
                .input(step.getInput())
                .expected(step.getExpected())
                .actual(step.getActual())
                .assertionType(step.getAssertion())
                .description(step.getDescription())
                .status(status)
                .errorMessage(errorMessage)
                .startTime(start)
                .endTime(LocalDateTime.now())
                .durationMs(durationMs)
                .screenshotPath(screenshotPath)
                .build();
    }

    private StepResult skippedResult(TestStep step, TestCase tc) {
        LocalDateTime now = LocalDateTime.now();
        return StepResult.builder()
                .tcId(tc.getTcId())
                .moduleName(tc.getModuleName())
                .stepNumber(step.getStep())
                .action(step.getAction())
                .target(step.getTarget())
                .input(step.getInput())
                .expected(step.getExpected())
                .assertionType(step.getAssertion())
                .description(step.getDescription())
                .status(StepStatus.SKIP)
                .errorMessage("Skipped due to prior step failure")
                .startTime(now)
                .endTime(now)
                .durationMs(0L)
                .build();
    }

    // ─── Driver config from Excel Config sheet ───────────────────────────────

    private void applyDriverConfig(ExecutionContext context) {
        String browser    = context.getConfig("browser", "");
        String headless   = context.getConfig("headless", "");
        if (!browser.isBlank()) {
            driverManager.configure(browser.toUpperCase().trim(),
                    headless.isBlank() ? false : Boolean.parseBoolean(headless));
            log.info("Driver config from Excel — browser={}, headless={}", browser, headless);
        }
    }

    // ─── Listener fan-out ────────────────────────────────────────────────────

    private void fire(ListenerAction action) {
        for (ExecutionListener l : listeners) {
            try { action.run(l); }
            catch (Exception e) { log.warn("Listener [{}] error: {}", l.getClass().getSimpleName(), e.getMessage()); }
        }
    }

    @FunctionalInterface
    private interface ListenerAction {
        void run(ExecutionListener l);
    }

    // ─── Util ────────────────────────────────────────────────────────────────

    private void sleepSilently(long ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private TestStep resolveStepForDisplay(TestStep step, ExecutionContext context) {
        return TestStep.builder()
                .sheetName(step.getSheetName())
                .tcId(step.getTcId())
                .step(step.getStep())
                .action(step.getAction())
                .target(context.resolve(step.getTarget()))
                .input(context.resolve(step.getInput()))
                .expected(context.resolve(step.getExpected()))
                .assertion(step.getAssertion())
                .description(step.getDescription())
                .build();
    }
}
