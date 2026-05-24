package com.autotest.parser;

import com.autotest.exception.ExcelParseException;
import com.autotest.model.TestCase;
import com.autotest.model.TestStep;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
public class ExcelParserImpl implements ExcelParser {

    // Column index mapping — must match the Excel DSL header layout
    private static final int COL_STEP        = 0;
    private static final int COL_ACTION      = 1;
    private static final int COL_TARGET      = 2;
    private static final int COL_VALUE       = 3;
    private static final int COL_DESCRIPTION = 4;
    private static final int HEADER_ROW_IDX  = 0;

    @Override
    public TestCase parse(InputStream inputStream, String testCaseName) {
        log.info("Parsing Excel test case: '{}'", testCaseName);
        List<TestStep> steps = new ArrayList<>();

        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) {
                throw new ExcelParseException("Excel file has no sheets");
            }

            int lastRow = sheet.getLastRowNum();
            log.debug("Sheet '{}' has {} rows (including header)", sheet.getSheetName(), lastRow + 1);

            for (int rowIdx = HEADER_ROW_IDX + 1; rowIdx <= lastRow; rowIdx++) {
                Row row = sheet.getRow(rowIdx);
                if (row == null || isRowEmpty(row)) {
                    continue;
                }
                TestStep step = parseRow(row, rowIdx);
                if (step != null) {
                    steps.add(step);
                    log.debug("Parsed: {}", step);
                }
            }

        } catch (IOException e) {
            throw new ExcelParseException("Failed to read Excel workbook", e);
        }

        log.info("Parsed {} test steps from Excel", steps.size());
        return TestCase.builder()
                .name(testCaseName)
                .steps(steps)
                .build();
    }

    @Override
    public TestCase parseFromFile(String filePath) {
        log.info("Reading Excel file: '{}'", filePath);
        String testCaseName = extractName(filePath);
        try (FileInputStream fis = new FileInputStream(filePath)) {
            return parse(fis, testCaseName);
        } catch (IOException e) {
            throw new ExcelParseException("Cannot open Excel file: " + filePath, e);
        }
    }

    private TestStep parseRow(Row row, int rowIdx) {
        try {
            String action = getCellString(row, COL_ACTION);
            if (action == null || action.isBlank()) {
                log.warn("Skipping row {} — Action column is empty", rowIdx + 1);
                return null;
            }
            return TestStep.builder()
                    .stepNumber(parseStepNumber(row, rowIdx))
                    .action(action.toUpperCase().trim())
                    .target(getCellString(row, COL_TARGET))
                    .value(getCellString(row, COL_VALUE))
                    .description(getCellString(row, COL_DESCRIPTION))
                    .build();
        } catch (Exception e) {
            throw new ExcelParseException("Error parsing row " + (rowIdx + 1) + ": " + e.getMessage(), e);
        }
    }

    private int parseStepNumber(Row row, int rowIdx) {
        Cell cell = row.getCell(COL_STEP);
        if (cell == null) return rowIdx;
        return switch (cell.getCellType()) {
            case NUMERIC -> (int) cell.getNumericCellValue();
            case STRING  -> {
                try { yield Integer.parseInt(cell.getStringCellValue().trim()); }
                catch (NumberFormatException e) { yield rowIdx; }
            }
            default -> rowIdx;
        };
    }

    private String getCellString(Row row, int colIdx) {
        Cell cell = row.getCell(colIdx);
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING  -> cell.getStringCellValue().trim();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> evaluateFormulaSafely(cell);
            default      -> null;
        };
    }

    private String evaluateFormulaSafely(Cell cell) {
        try {
            return cell.getStringCellValue().trim();
        } catch (Exception e) {
            try {
                return String.valueOf((long) cell.getNumericCellValue());
            } catch (Exception ex) {
                return null;
            }
        }
    }

    private boolean isRowEmpty(Row row) {
        for (int c = row.getFirstCellNum(); c < row.getLastCellNum(); c++) {
            String val = getCellString(row, c);
            if (val != null && !val.isBlank()) return false;
        }
        return true;
    }

    private String extractName(String filePath) {
        String name = filePath.replaceAll(".*[/\\\\]", "");
        return name.replaceFirst("\\.[^.]+$", "");
    }
}
