package com.autotest.parser;

import com.autotest.model.TestCase;
import com.autotest.model.TestStep;
import com.autotest.utils.SampleExcelGenerator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class ExcelParserTest {

    private final ExcelParser parser = new ExcelParserImpl();

    @TempDir
    static Path tempDir;

    static Path sampleExcelPath;

    @BeforeAll
    static void generateSampleExcel() throws IOException {
        sampleExcelPath = tempDir.resolve("testcase.xlsx");
        SampleExcelGenerator.generateSampleTestcase(sampleExcelPath.toString());
    }

    @Test
    void parseFromFile_shouldReturnTestCaseWithSteps() {
        TestCase testCase = parser.parseFromFile(sampleExcelPath.toString());

        assertThat(testCase).isNotNull();
        assertThat(testCase.getName()).isEqualTo("testcase");
        assertThat(testCase.getSteps()).isNotEmpty();
    }

    @Test
    void parseFromFile_shouldReturnCorrectNumberOfSteps() {
        TestCase testCase = parser.parseFromFile(sampleExcelPath.toString());
        assertThat(testCase.getSteps()).hasSize(7);
    }

    @Test
    void parseFromFile_firstStepShouldBeOpenUrl() {
        TestCase testCase = parser.parseFromFile(sampleExcelPath.toString());

        TestStep first = testCase.getSteps().get(0);
        assertThat(first.getStepNumber()).isEqualTo(1);
        assertThat(first.getAction()).isEqualTo("OPEN_URL");
        assertThat(first.getValue()).startsWith("https://");
        assertThat(first.getTarget()).isNullOrEmpty();
    }

    @Test
    void parseFromFile_inputStepShouldHaveTargetAndValue() {
        TestCase testCase = parser.parseFromFile(sampleExcelPath.toString());

        TestStep inputStep = testCase.getSteps().get(1); // Step 2
        assertThat(inputStep.getAction()).isEqualTo("INPUT");
        assertThat(inputStep.getTarget()).isEqualTo("username");
        assertThat(inputStep.getValue()).isEqualTo("Admin");
    }

    @Test
    void parse_fromInputStream_shouldWork() throws IOException {
        try (FileInputStream fis = new FileInputStream(sampleExcelPath.toFile())) {
            TestCase testCase = parser.parse(fis, "MyTest");
            assertThat(testCase.getName()).isEqualTo("MyTest");
            assertThat(testCase.getSteps()).isNotEmpty();
        }
    }

    @Test
    void parseFromFile_allActionsShouldBeUpperCase() {
        TestCase testCase = parser.parseFromFile(sampleExcelPath.toString());
        List<String> actions = testCase.getSteps().stream().map(TestStep::getAction).toList();
        actions.forEach(action -> assertThat(action).isEqualTo(action.toUpperCase()));
    }
}
