package com.autotest.utils;

import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Slf4j
@Component
public class ScreenshotUtils {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    @Value("${reporting.screenshot-dir:reports/screenshots}")
    private String outputDir;

    public String takeScreenshot(WebDriver driver, String name) {
        try {
            Path dir = Paths.get(outputDir);
            Files.createDirectories(dir);

            String filename = sanitize(name) + "_" + LocalDateTime.now().format(TIMESTAMP) + ".png";
            Path target = dir.resolve(filename);

            File source = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            Files.copy(source.toPath(), target, StandardCopyOption.REPLACE_EXISTING);

            String absolute = target.toAbsolutePath().toString();
            log.info("Screenshot saved: {}", absolute);
            return absolute;

        } catch (IOException e) {
            throw new RuntimeException("Failed to save screenshot '" + name + "': " + e.getMessage(), e);
        }
    }

    private String sanitize(String name) {
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
