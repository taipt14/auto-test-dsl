package com.autotest.reporting.listener;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.markuputils.ExtentColor;
import com.aventstack.extentreports.markuputils.MarkupHelper;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import com.autotest.config.ReportConfig;
import com.autotest.model.*;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates an interactive HTML report (ExtentReports 5) grouped by Module → TestCase.
 *
 * Report tree:
 *   ► Module (sheet name)
 *     ► TC_ID
 *       ► Step logs with Expected / Actual / Assertion
 *
 * Report is flushed on {@link #onExecutionComplete}. Dark theme + timeline enabled.
 */
@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class ExtentReportListener implements ExecutionListener {

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ReportConfig config;

    private ExtentReports             extent;
    private String                    reportPath;
    private final Map<String, ExtentTest> moduleTests = new LinkedHashMap<>();
    private final Map<String, ExtentTest> tcTests     = new LinkedHashMap<>();

    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(Paths.get(config.getOutputDir()));
        Files.createDirectories(Paths.get(config.getScreenshotDir()));

        reportPath = Paths.get(config.getOutputDir(), config.getReportFileName())
                .toAbsolutePath().toString();

        ExtentSparkReporter spark = new ExtentSparkReporter(reportPath);
        spark.config().setTheme(config.isDarkTheme() ? Theme.DARK : Theme.STANDARD);
        spark.config().setDocumentTitle(config.getReportTitle());
        spark.config().setReportName(config.getReportName());
        spark.config().setTimelineEnabled(config.isTimelineEnabled());
        spark.config().setEncoding("UTF-8");

        extent = new ExtentReports();
        extent.attachReporter(spark);
        extent.setSystemInfo("OS",          System.getProperty("os.name"));
        extent.setSystemInfo("Java",        System.getProperty("java.version"));
        extent.setSystemInfo("Browser",     config.getBrowser());
        extent.setSystemInfo("Environment", config.getEnvironment());

        log.info("ExtentReportListener initialised → {}", reportPath);
    }

    // ── Module ────────────────────────────────────────────────────────────────

    @Override
    public void onModuleStart(String moduleName) {
        ExtentTest t = extent.createTest("<b>[Module]</b> " + moduleName);
        moduleTests.put(moduleName, t);
    }

    @Override
    public void onModuleFinish(String moduleName, List<TestCaseResult> results) {
        long passed = results.stream().filter(TestCaseResult::isSuccess).count();
        ExtentTest t = moduleTests.get(moduleName);
        if (t == null) return;
        t.info(String.format("Module finished — %d/%d test cases passed", passed, results.size()));
    }

    // ── TestCase ──────────────────────────────────────────────────────────────

    @Override
    public void onTestCaseStart(TestCase tc) {
        ExtentTest module = moduleTests.get(tc.getModuleName());
        if (module == null) return;
        ExtentTest tcTest = module.createNode(
                "<b>" + tc.getTcId() + "</b>",
                "Steps: " + tc.getTotalSteps());
        tcTests.put(tcKey(tc.getModuleName(), tc.getTcId()), tcTest);
    }

    @Override
    public void onTestCaseFinish(TestCaseResult r) {
        ExtentTest t = tcTest(r.getModuleName(), r.getTcId());
        if (t == null) return;

        String[][] summary = {
            {"Metric", "Value"},
            {"Status",     r.isSuccess() ? "PASSED" : "FAILED"},
            {"Pass Rate",  String.format("%.1f%%", r.getPassRate())},
            {"Total Steps", String.valueOf(r.getTotalSteps())},
            {"Passed",     String.valueOf(r.getPassedSteps())},
            {"Failed",     String.valueOf(r.getFailedSteps())},
            {"Skipped",    String.valueOf(r.getSkippedSteps())},
            {"Duration",   r.getTotalDurationMs() + " ms"}
        };

        Status status = r.isSuccess() ? Status.PASS : Status.FAIL;
        t.log(status, MarkupHelper.createTable(summary));
        extent.flush();
    }

    // ── Step ──────────────────────────────────────────────────────────────────

    @Override
    public void onStepStart(TestStep step) {
        ExtentTest t = tcTest(step.getSheetName(), step.getTcId());
        if (t == null) return;
        t.info(String.format(
                "<b>Step %d</b> | <code>%s</code>" +
                " | target=<i>%s</i> input=<i>%s</i> expected=<i>%s</i> assertion=<i>%s</i>" +
                " | <small>%s</small>",
                step.getStep(),
                nvl(step.getAction()),
                nvl(step.getTarget()),
                nvl(step.getInput()),
                nvl(step.getExpected()),
                nvl(step.getAssertion()),
                nvl(step.getDescription())));
    }

    @Override
    public void onStepPass(StepResult r) {
        ExtentTest t = tcTest(r.getModuleName(), r.getTcId());
        if (t == null) return;

        String detail = r.getActual() != null
                ? String.format(" | actual=<b>%s</b>", r.getActual())
                : "";
        t.log(Status.PASS, MarkupHelper.createLabel(
                String.format("✔ Step %d [%s] (%d ms)%s",
                        r.getStepNumber(), r.getAction(), r.getDurationMs(), detail),
                ExtentColor.GREEN));
    }

    @Override
    public void onStepFail(StepResult r) {
        ExtentTest t = tcTest(r.getModuleName(), r.getTcId());
        if (t == null) return;

        t.log(Status.FAIL, MarkupHelper.createLabel(
                String.format("✘ Step %d [%s] (%d ms)", r.getStepNumber(), r.getAction(), r.getDurationMs()),
                ExtentColor.RED));

        // Expected vs Actual table
        if (r.getExpected() != null || r.getActual() != null) {
            String[][] diff = {
                {"", "Value"},
                {"Expected", nvl(r.getExpected())},
                {"Actual",   nvl(r.getActual())},
                {"Assertion", nvl(r.getAssertionType())}
            };
            t.fail(MarkupHelper.createTable(diff));
        }

        if (r.getErrorMessage() != null) {
            t.fail("<b>Error:</b> " + r.getErrorMessage());
        }

        if (r.getScreenshotPath() != null) {
            try {
                t.fail(MediaEntityBuilder
                        .createScreenCaptureFromPath(r.getScreenshotPath(), "Failure Screenshot")
                        .build());
            } catch (Exception e) {
                log.warn("Could not embed screenshot: {}", e.getMessage());
                t.info("Screenshot: " + r.getScreenshotPath());
            }
        }
    }

    @Override
    public void onStepSkip(StepResult r) {
        ExtentTest t = tcTest(r.getModuleName(), r.getTcId());
        if (t == null) return;
        t.log(Status.SKIP, MarkupHelper.createLabel(
                String.format("⊘ Step %d [%s] SKIPPED", r.getStepNumber(), r.getAction()),
                ExtentColor.ORANGE));
    }

    // ── Summary ───────────────────────────────────────────────────────────────

    @Override
    public void onExecutionComplete(ExecutionSummary s) {
        ExtentTest summaryTest = extent.createTest("EXECUTION SUMMARY");
        String[][] data = {
            {"Metric", "Value"},
            {"Total Modules",     String.valueOf(s.getTotalModules())},
            {"Total Test Cases",  String.valueOf(s.getTotalTestCases())},
            {"Passed TCs",        String.valueOf(s.getPassedTestCases())},
            {"Failed TCs",        String.valueOf(s.getFailedTestCases())},
            {"TC Pass Rate",      String.format("%.1f%%", s.getTestCasePassRate())},
            {"Total Steps",       String.valueOf(s.getTotalSteps())},
            {"Passed Steps",      String.valueOf(s.getPassedSteps())},
            {"Failed Steps",      String.valueOf(s.getFailedSteps())},
            {"Skipped Steps",     String.valueOf(s.getSkippedSteps())},
            {"Step Pass Rate",    String.format("%.1f%%", s.getStepPassRate())},
            {"Execution Time",    s.getExecutionTimeMs() + " ms"},
            {"Start Time",        s.getStartTime()  != null ? s.getStartTime().format(DT)  : "-"},
            {"End Time",          s.getEndTime()    != null ? s.getEndTime().format(DT)    : "-"}
        };

        Status overall = s.getFailedTestCases() == 0 ? Status.PASS : Status.FAIL;
        summaryTest.log(overall, MarkupHelper.createTable(data));

        extent.flush();
        log.info("HTML Report → file:///{}", reportPath.replace("\\", "/"));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private ExtentTest tcTest(String module, String tcId) {
        return tcTests.get(tcKey(module, tcId));
    }

    private String tcKey(String module, String tcId) {
        return module + "::" + tcId;
    }

    private String nvl(String s) { return s != null ? s : ""; }
}
