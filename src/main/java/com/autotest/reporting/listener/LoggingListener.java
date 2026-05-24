package com.autotest.reporting.listener;

import com.autotest.model.StepResult;
import com.autotest.model.TestCase;
import com.autotest.model.TestCaseResult;
import com.autotest.model.TestStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * ExecutionListener that writes structured execution logs via SLF4J.
 * Output goes to console and logs/automation.log (configured in logback-spring.xml).
 *
 * Order(1) ensures this fires before the report listener so log entries
 * appear before the report is written.
 */
@Slf4j
@Component
@Order(1)
public class LoggingListener implements ExecutionListener {

    @Override
    public void onTestStart(TestCase testCase) {
        log.info("");
        log.info("╔══════════════════════════════════════════════════════════════╗");
        log.info("║  TEST START : {}", testCase.getName());
        log.info("║  Steps      : {}", testCase.getTotalSteps());
        log.info("╚══════════════════════════════════════════════════════════════╝");
    }

    @Override
    public void onStepStart(TestStep step) {
        log.info("  ► Step {:2d} | {:<12s} | target='{}' value='{}' — {}",
                step.getStepNumber(),
                step.getAction(),
                nvl(step.getTarget()),
                nvl(step.getValue()),
                nvl(step.getDescription()));
    }

    @Override
    public void onStepPass(StepResult result) {
        log.info("    ✔  PASS  ({} ms)", result.getDurationMs());
    }

    @Override
    public void onStepFail(StepResult result) {
        log.error("    ✘  FAIL  ({} ms) — {}", result.getDurationMs(), result.getMessage());
        if (result.getScreenshotPath() != null) {
            log.info("    Screenshot → {}", result.getScreenshotPath());
        }
        if (result.getErrorStacktrace() != null) {
            log.debug("    Stacktrace:\n{}", result.getErrorStacktrace());
        }
    }

    @Override
    public void onStepSkip(StepResult result) {
        log.warn("    ⊘  SKIP  — step {} [{}] skipped due to prior failure",
                result.getStepNumber(), result.getAction());
    }

    @Override
    public void onTestFinish(TestCaseResult result) {
        String status = result.isSuccess() ? "✔  PASSED" : "✘  FAILED";
        log.info("");
        log.info("╔══════════════════════════════════════════════════════════════╗");
        log.info("║  TEST FINISH: {}", result.getTestCaseName());
        log.info("║  Status     : {}", status);
        log.info("║  Steps      : {} pass / {} fail / {} skip / {} total",
                result.getPassedSteps(), result.getFailedSteps(),
                result.getSkippedSteps(), result.getTotalSteps());
        log.info("║  Pass Rate  : {}%", String.format("%.1f", result.getPassRate()));
        log.info("║  Duration   : {} ms", result.getTotalDurationMs());
        log.info("╚══════════════════════════════════════════════════════════════╝");
        log.info("");
    }

    private String nvl(String s) {
        return s != null ? s : "";
    }
}
