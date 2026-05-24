package com.autotest.reporting.service;

import com.autotest.config.ReportConfig;
import com.autotest.driver.DriverManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Captures failure screenshots and saves them to the configured screenshot directory.
 *
 * Naming convention: {testCaseName}_step_{stepNumber}_{yyyyMMdd_HHmmss_SSS}.png
 * Example: TC_Login_step_3_20260524_185032_441.png
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScreenshotService {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private final DriverManager driverManager;
    private final ReportConfig reportConfig;

    /**
     * Captures a screenshot for the given test case step.
     * Returns the absolute path of the saved PNG, or null if capture failed.
     */
    public String capture(String testCaseName, int stepNumber) {
        if (!driverManager.isDriverInitialized()) {
            log.warn("Driver not active — skipping screenshot for step {}", stepNumber);
            return null;
        }

        try {
            WebDriver driver = driverManager.getDriver();
            Path dir = Paths.get(reportConfig.getScreenshotDir());
            Files.createDirectories(dir);

            String timestamp = LocalDateTime.now().format(TIMESTAMP);
            String fileName = sanitize(testCaseName)
                    + "_step_" + stepNumber
                    + "_" + timestamp
                    + ".png";

            Path destPath = dir.resolve(fileName);
            File srcFile = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            Files.copy(srcFile.toPath(), destPath, StandardCopyOption.REPLACE_EXISTING);

            String absolute = destPath.toAbsolutePath().toString();
            log.info("Screenshot saved → {}", absolute);
            return absolute;

        } catch (IOException e) {
            log.error("Failed to save screenshot for step {}: {}", stepNumber, e.getMessage());
            return null;
        } catch (Exception e) {
            log.warn("Screenshot capture failed for step {}: {}", stepNumber, e.getMessage());
            return null;
        }
    }

    private String sanitize(String name) {
        return (name != null ? name : "unknown").replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
