package com.autotest.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "reporting")
public class ReportConfig {

    /** Directory for HTML report and screenshots */
    private String outputDir = "reports";

    /** Sub-directory inside outputDir for screenshots */
    private String screenshotDir = "reports/screenshots";

    /** HTML report file name (overwritten on each run) */
    private String reportFileName = "report.html";

    /** Display name shown in the report header */
    private String reportName = "DLS Automation Report";

    /** Browser tab title */
    private String reportTitle = "Test Execution Report";

    /** Use dark theme for Extent Spark Report */
    private boolean darkTheme = true;

    /** Show timeline chart in report */
    private boolean timelineEnabled = true;

    /** Number of retries on step failure (0 = no retry) */
    private int retryCount = 0;

    /** Stop remaining steps when a step fails */
    private boolean stopOnFail = true;

    /** Target environment label shown in report */
    private String environment = "DEV";

    /** Browser label shown in report (informational) */
    private String browser = "CHROME";
}
