package com.autotest.runner;

import com.autotest.context.ExecutionContext;
import com.autotest.executor.TestExecutor;
import com.autotest.model.ExecutionSummary;
import com.autotest.model.TestStep;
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
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class TestSuiteRunner implements CommandLineRunner {

    private final ExcelParser         excelParser;
    private final TestExecutor        testExecutor;
    private final SampleExcelGenerator sampleGenerator;

    @Value("${testcase.file.path:src/main/resources/testdata/automation-testcase.xlsx}")
    private String testcaseFilePath;

    @Override
    public void run(String... args) {
        log.info("═══════════════════════════════════════════════════════════════");
        log.info("  Enterprise Automation Framework — Starting");
        log.info("  Workbook : {}", Paths.get(testcaseFilePath).toAbsolutePath());
        log.info("═══════════════════════════════════════════════════════════════");

        ensureWorkbookExists();

        // 1. Build ExecutionContext (Config sheet + TestData sheet)
        ExecutionContext context = excelParser.buildExecutionContext(testcaseFilePath);

        // 2. Parse all business sheets
        Map<String, Map<String, List<TestStep>>> workbook = excelParser.parse(testcaseFilePath);

        if (workbook.isEmpty()) {
            log.warn("No test cases found in workbook. Nothing to execute.");
            return;
        }

        int totalTc = workbook.values().stream().mapToInt(Map::size).sum();
        log.info("Loaded {} module(s), {} test case(s) total.", workbook.size(), totalTc);

        // 3. Execute
        ExecutionSummary summary = testExecutor.executeAll(workbook, context);

        // 4. Exit code
        if (summary.getFailedTestCases() > 0) {
            log.error("Execution FAILED — {}/{} test cases passed.",
                    summary.getPassedTestCases(), summary.getTotalTestCases());
            System.exit(1);
        }

        log.info("Execution PASSED — all {} test case(s) succeeded.", summary.getTotalTestCases());
    }

    private void ensureWorkbookExists() {
        if (Files.exists(Paths.get(testcaseFilePath))) return;

        log.info("Workbook not found — generating sample at '{}'", testcaseFilePath);
        try {
            sampleGenerator.generate(testcaseFilePath);
            log.info("Sample workbook generated successfully.");
        } catch (IOException e) {
            throw new RuntimeException("Could not generate sample workbook: " + testcaseFilePath, e);
        }
    }
}
