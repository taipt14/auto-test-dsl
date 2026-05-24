package com.autotest.reporting.listener;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.markuputils.CodeLanguage;
import com.aventstack.extentreports.markuputils.ExtentColor;
import com.aventstack.extentreports.markuputils.MarkupHelper;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import com.autotest.config.ReportConfig;
import com.autotest.model.StepResult;
import com.autotest.model.TestCase;
import com.autotest.model.TestCaseResult;
import com.autotest.model.TestStep;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.format.DateTimeFormatter;

/**
 * ExecutionListener that generates an interactive HTML report using ExtentReports 5.
 *
 * Report path: {reporting.output-dir}/report.html
 * Screenshots embedded on failure.
 * System info (OS, Java, Browser, Env) shown in the report sidebar.
 *
 * Order(2) — fires after LoggingListener so logs appear before report flush.
 */
@Slf4j
@Component
@Order(2)
@RequiredArgsConstructor
public class ExtentReportListener implements ExecutionListener, DisposableBean {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ReportConfig reportConfig;

    private ExtentReports extent;
    private ExtentTest currentTest;
    private String reportPath;

    @PostConstruct
    public void init() throws IOException {
        Path outputDir = Paths.get(reportConfig.getOutputDir());
        Files.createDirectories(outputDir);
        Files.createDirectories(Paths.get(reportConfig.getScreenshotDir()));

        reportPath = outputDir.resolve(reportConfig.getReportFileName()).toAbsolutePath().toString();

        ExtentSparkReporter spark = new ExtentSparkReporter(reportPath);
        spark.config().setTheme(reportConfig.isDarkTheme() ? Theme.DARK : Theme.STANDARD);
        spark.config().setDocumentTitle(reportConfig.getReportTitle());
        spark.config().setReportName(reportConfig.getReportName());
        spark.config().setTimelineEnabled(reportConfig.isTimelineEnabled());
        spark.config().setEncoding("UTF-8");

        extent = new ExtentReports();
        extent.attachReporter(spark);

        extent.setSystemInfo("OS",          System.getProperty("os.name") + " " + System.getProperty("os.arch"));
        extent.setSystemInfo("Java",        System.getProperty("java.version"));
        extent.setSystemInfo("Browser",     reportConfig.getBrowser());
        extent.setSystemInfo("Environment", reportConfig.getEnvironment());
        extent.setSystemInfo("Report Path", reportPath);

        log.info("ExtentReports initialized → {}", reportPath);
    }

    // ─── Lifecycle events ────────────────────────────────────────────────────

    @Override
    public void onTestStart(TestCase testCase) {
        currentTest = extent.createTest(
                "<b>" + testCase.getName() + "</b>",
                "Total steps: " + testCase.getTotalSteps()
        );
        currentTest.info("Test started at: " + java.time.LocalDateTime.now().format(DT_FMT));
    }

    @Override
    public void onStepStart(TestStep step) {
        if (currentTest == null) return;
        currentTest.info(String.format(
                "<b>Step %d</b> | <code>%s</code> | target=<i>%s</i> value=<i>%s</i>",
                step.getStepNumber(),
                step.getAction(),
                nvl(step.getTarget()),
                nvl(step.getValue())
        ));
    }

    @Override
    public void onStepPass(StepResult result) {
        if (currentTest == null) return;
        currentTest.log(
                Status.PASS,
                MarkupHelper.createLabel(
                        String.format("✔ Step %d [%s]  (%d ms)",
                                result.getStepNumber(), result.getAction(), result.getDurationMs()),
                        ExtentColor.GREEN
                )
        );
    }

    @Override
    public void onStepFail(StepResult result) {
        if (currentTest == null) return;

        // 1. Failure label
        currentTest.log(
                Status.FAIL,
                MarkupHelper.createLabel(
                        String.format("✘ Step %d [%s]  (%d ms)",
                                result.getStepNumber(), result.getAction(), result.getDurationMs()),
                        ExtentColor.RED
                )
        );

        // 2. Error message
        currentTest.fail("<b>Error:</b> " + result.getMessage());

        // 3. Stacktrace (collapsible code block)
        if (result.getErrorStacktrace() != null) {
            currentTest.fail(MarkupHelper.createCodeBlock(result.getErrorStacktrace(), CodeLanguage.XML));
        }

        // 4. Screenshot
        if (result.getScreenshotPath() != null) {
            try {
                currentTest.fail(
                        com.aventstack.extentreports.MediaEntityBuilder
                                .createScreenCaptureFromPath(result.getScreenshotPath(), "Failure Screenshot")
                                .build()
                );
            } catch (Exception e) {
                log.warn("Could not embed screenshot in report: {}", e.getMessage());
                currentTest.info("Screenshot path: " + result.getScreenshotPath());
            }
        }
    }

    @Override
    public void onStepSkip(StepResult result) {
        if (currentTest == null) return;
        currentTest.log(
                Status.SKIP,
                MarkupHelper.createLabel(
                        String.format("⊘ Step %d [%s] SKIPPED (prior failure)",
                                result.getStepNumber(), result.getAction()),
                        ExtentColor.ORANGE
                )
        );
    }

    @Override
    public void onTestFinish(TestCaseResult result) {
        if (currentTest == null) return;

        // Summary table
        String summary = buildSummaryHtml(result);
        if (result.isSuccess()) {
            currentTest.pass(summary);
        } else {
            currentTest.fail(summary);
        }

        extent.flush();
        log.info("HTML Report → file:///{}", reportPath.replace("\\", "/"));
    }

    // ─── Spring DisposableBean ────────────────────────────────────────────────

    @Override
    public void destroy() {
        if (extent != null) {
            extent.flush();
        }
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private String buildSummaryHtml(TestCaseResult r) {
        return String.format("""
                <table style='border-collapse:collapse;width:100%%'>
                  <tr><td style='padding:4px 8px'><b>Status</b></td>
                      <td style='padding:4px 8px'>%s</td></tr>
                  <tr><td style='padding:4px 8px'><b>Total Steps</b></td>
                      <td style='padding:4px 8px'>%d</td></tr>
                  <tr><td style='padding:4px 8px'><b>Passed</b></td>
                      <td style='padding:4px 8px;color:green'>%d</td></tr>
                  <tr><td style='padding:4px 8px'><b>Failed</b></td>
                      <td style='padding:4px 8px;color:red'>%d</td></tr>
                  <tr><td style='padding:4px 8px'><b>Skipped</b></td>
                      <td style='padding:4px 8px;color:orange'>%d</td></tr>
                  <tr><td style='padding:4px 8px'><b>Pass Rate</b></td>
                      <td style='padding:4px 8px'>%.1f%%</td></tr>
                  <tr><td style='padding:4px 8px'><b>Duration</b></td>
                      <td style='padding:4px 8px'>%d ms</td></tr>
                </table>
                """,
                r.isSuccess() ? "<span style='color:green'>PASSED</span>" : "<span style='color:red'>FAILED</span>",
                r.getTotalSteps(), r.getPassedSteps(), r.getFailedSteps(),
                r.getSkippedSteps(), r.getPassRate(), r.getTotalDurationMs()
        );
    }

    private String nvl(String s) {
        return s != null ? s : "";
    }
}
