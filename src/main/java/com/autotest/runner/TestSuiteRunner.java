package com.autotest.runner;

import com.autotest.executor.TestExecutor;
import com.autotest.model.TestCase;
import com.autotest.model.TestCaseResult;
import com.autotest.parser.ExcelParser;
import com.autotest.utils.SampleExcelGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

@Slf4j
@Component
@RequiredArgsConstructor
public class TestSuiteRunner implements CommandLineRunner {

    private final ExcelParser  excelParser;
    private final TestExecutor testExecutor;

    @Value("${testcase.file.path:src/main/resources/testdata/testcase.xlsx}")
    private String testCaseFilePath;

    @Override
    public void run(String... args) {
        log.info("DLS Auto Test Framework starting...");
        log.info("Test case file: {}", Paths.get(testCaseFilePath).toAbsolutePath());

        ensureTestDataExists();

        TestCase testCase = excelParser.parseFromFile(testCaseFilePath);
        log.info("Loaded '{}' — {} steps", testCase.getName(), testCase.getTotalSteps());

        TestCaseResult result = testExecutor.execute(testCase);

        if (!result.isSuccess()) {
            log.error("Execution FAILED ({}/{} steps passed). Exiting with code 1.",
                    result.getPassedSteps(), result.getTotalSteps());
            System.exit(1);
        }

        log.info("Execution PASSED — all {} steps succeeded.", result.getTotalSteps());
    }

    private void ensureTestDataExists() {
        if (Files.exists(Paths.get(testCaseFilePath))) return;

        log.info("Test case file not found — generating sample at '{}'", testCaseFilePath);
        try {
            SampleExcelGenerator.generateSampleTestcase(testCaseFilePath);
        } catch (IOException e) {
            throw new RuntimeException("Could not generate sample Excel: " + testCaseFilePath, e);
        }
    }
}
