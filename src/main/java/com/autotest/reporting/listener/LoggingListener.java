package com.autotest.reporting.listener;

import com.autotest.model.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Writes structured execution logs via SLF4J → console + logs/automation.log.
 * Order(1) ensures this fires before the report listener.
 */
@Slf4j
@Component
@Order(1)
public class LoggingListener implements ExecutionListener {

    private static final String LINE = "╠══════════════════════════════════════════════════════════════╣";
    private static final String TOP  = "╔══════════════════════════════════════════════════════════════╗";
    private static final String BOT  = "╚══════════════════════════════════════════════════════════════╝";

    // ── Module ────────────────────────────────────────────────────────────────

    @Override
    public void onModuleStart(String moduleName) {
        log.info("");
        log.info("┌─ MODULE START ─────────────────────────────────────────────────");
        log.info("│  Module : {}", moduleName);
        log.info("└────────────────────────────────────────────────────────────────");
    }

    @Override
    public void onModuleFinish(String moduleName, List<TestCaseResult> results) {
        long passed = results.stream().filter(TestCaseResult::isSuccess).count();
        log.info("└─ MODULE FINISH ── {} ─── {}/{} TC passed", moduleName, passed, results.size());
        log.info("");
    }

    // ── TestCase ──────────────────────────────────────────────────────────────

    @Override
    public void onTestCaseStart(TestCase tc) {
        log.info(TOP);
        log.info("║  TC START  : [{}] {}", tc.getModuleName(), tc.getTcId());
        log.info("║  Steps     : {}", tc.getTotalSteps());
        log.info(LINE);
    }

    @Override
    public void onTestCaseFinish(TestCaseResult r) {
        String status = r.isSuccess() ? "✔ PASSED" : "✘ FAILED";
        log.info(LINE);
        log.info("║  TC FINISH : [{}] {}", r.getModuleName(), r.getTcId());
        log.info("║  Status    : {}", status);
        log.info("║  Steps     : {} pass / {} fail / {} skip / {} total",
                r.getPassedSteps(), r.getFailedSteps(), r.getSkippedSteps(), r.getTotalSteps());
        log.info("║  Pass Rate : {}%   Duration: {} ms",
                String.format("%.1f", r.getPassRate()), r.getTotalDurationMs());
        log.info(BOT);
        log.info("");
    }

    // ── Step ──────────────────────────────────────────────────────────────────

    @Override
    public void onStepStart(TestStep step) {
        log.info("  ► Step {:>2} | {:12s} | target=[{}] input=[{}] expected=[{}] assertion=[{}]  {}",
                step.getStep(),
                nvl(step.getAction()),
                nvl(step.getTarget()),
                nvl(step.getInput()),
                nvl(step.getExpected()),
                nvl(step.getAssertion()),
                nvl(step.getDescription()));
    }

    @Override
    public void onStepPass(StepResult r) {
        if (r.getActual() != null) {
            log.info("    ✔ PASS ({} ms)  actual=[{}]", r.getDurationMs(), r.getActual());
        } else {
            log.info("    ✔ PASS ({} ms)", r.getDurationMs());
        }
    }

    @Override
    public void onStepFail(StepResult r) {
        log.error("    ✘ FAIL ({} ms) — {}", r.getDurationMs(), r.getErrorMessage());
        if (r.getActual()        != null) log.error("      actual   : [{}]", r.getActual());
        if (r.getExpected()      != null) log.error("      expected : [{}]", r.getExpected());
        if (r.getScreenshotPath() != null) log.info("      screenshot → {}", r.getScreenshotPath());
    }

    @Override
    public void onStepSkip(StepResult r) {
        log.warn("    ⊘ SKIP  — step {} [{}]", r.getStepNumber(), r.getAction());
    }

    // ── Summary ───────────────────────────────────────────────────────────────

    @Override
    public void onExecutionComplete(ExecutionSummary s) {
        log.info("");
        log.info("╔══════════════════════════════════════════════════════════════╗");
        log.info("║              EXECUTION COMPLETE — SUMMARY                    ║");
        log.info("╠══════════════════════════════════════════════════════════════╣");
        log.info("║  Modules     : {}", s.getTotalModules());
        log.info("║  Test Cases  : {} total / {} passed / {} failed",
                s.getTotalTestCases(), s.getPassedTestCases(), s.getFailedTestCases());
        log.info("║  Steps       : {} total / {} passed / {} failed / {} skipped",
                s.getTotalSteps(), s.getPassedSteps(), s.getFailedSteps(), s.getSkippedSteps());
        log.info("║  TC Pass Rate: {}%", String.format("%.1f", s.getTestCasePassRate()));
        log.info("║  Duration    : {} ms", s.getExecutionTimeMs());
        log.info("╚══════════════════════════════════════════════════════════════╝");
        log.info("");
    }

    private String nvl(String s) { return s != null ? s : ""; }
}
