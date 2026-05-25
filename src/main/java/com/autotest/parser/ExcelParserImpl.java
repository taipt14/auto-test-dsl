package com.autotest.parser;

import com.autotest.context.ExecutionContext;
import com.autotest.exception.ExcelParseException;
import com.autotest.model.TestStep;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.*;

/**
 * Reads a multi-sheet workbook and produces:
 *   Map&lt;moduleName, Map&lt;tcId, List&lt;TestStep&gt;&gt;&gt;
 *
 * Sheet column layout (0-based):
 *   0=TC_ID  1=Step  2=Action  3=Target  4=Input  5=Expected  6=Assertion  7=Description
 *
 * Sheets named "Config" or "TestData" (case-insensitive) are reserved and skipped
 * during test parsing but are read by {@link #buildExecutionContext}.
 */
@Slf4j
@Component
public class ExcelParserImpl implements ExcelParser {

    private static final Set<String> RESERVED_SHEETS = Set.of("config", "testdata");

    private static final int COL_TC_ID       = 0;
    private static final int COL_STEP        = 1;
    private static final int COL_ACTION      = 2;
    private static final int COL_TARGET      = 3;
    private static final int COL_INPUT       = 4;
    private static final int COL_EXPECTED    = 5;
    private static final int COL_ASSERTION   = 6;
    private static final int COL_DESCRIPTION = 7;

    // ─── Public API ──────────────────────────────────────────────────────────

    @Override
    public Map<String, Map<String, List<TestStep>>> parse(String filePath) {
        log.info("Parsing workbook: {}", filePath);
        Map<String, Map<String, List<TestStep>>> result = new LinkedHashMap<>();

        try (Workbook wb = open(filePath)) {
            for (Sheet sheet : wb) {
                if (isReserved(sheet.getSheetName())) {
                    log.debug("Skipping reserved sheet: {}", sheet.getSheetName());
                    continue;
                }
                Map<String, List<TestStep>> module = parseBusinessSheet(sheet);
                if (!module.isEmpty()) {
                    result.put(sheet.getSheetName(), module);
                    log.info("Module [{}] → {} test case(s)", sheet.getSheetName(), module.size());
                }
            }
        } catch (IOException e) {
            throw new ExcelParseException("Cannot open workbook: " + filePath, e);
        }

        log.info("Loaded {} module(s) from workbook", result.size());
        return result;
    }

    @Override
    public ExecutionContext buildExecutionContext(String filePath) {
        Map<String, String> testData = new HashMap<>();
        Map<String, String> config   = new HashMap<>();

        try (Workbook wb = open(filePath)) {
            Sheet tdSheet  = findSheet(wb, "testdata");
            Sheet cfgSheet = findSheet(wb, "config");

            if (tdSheet  != null) { testData = readKeyValueSheet(tdSheet);  log.info("TestData: {} entries", testData.size()); }
            if (cfgSheet != null) { config   = readKeyValueSheet(cfgSheet); log.info("Config:   {} entries", config.size());   }
        } catch (IOException e) {
            log.warn("Could not build ExecutionContext from '{}': {}", filePath, e.getMessage());
        }

        return new ExecutionContext(testData, config);
    }

    // ─── Sheet parsing ───────────────────────────────────────────────────────

    private Map<String, List<TestStep>> parseBusinessSheet(Sheet sheet) {
        Map<String, List<TestStep>> tcMap = new LinkedHashMap<>();
        int last = sheet.getLastRowNum();

        for (int i = 1; i <= last; i++) {        // row 0 = header
            Row row = sheet.getRow(i);
            if (row == null || isBlankRow(row)) continue;

            String tcId = cellStr(row, COL_TC_ID);
            if (tcId == null || tcId.isBlank()) continue;

            TestStep step = parseRow(row, sheet.getSheetName(), tcId.trim());
            tcMap.computeIfAbsent(step.getTcId(), k -> new ArrayList<>()).add(step);
        }
        return tcMap;
    }

    private TestStep parseRow(Row row, String sheetName, String tcId) {
        return TestStep.builder()
                .sheetName(sheetName)
                .tcId(tcId)
                .step(parseStepNum(row))
                .action(upper(cellStr(row, COL_ACTION)))
                .target(cellStr(row, COL_TARGET))
                .input(cellStr(row, COL_INPUT))
                .expected(cellStr(row, COL_EXPECTED))
                .assertion(cellStr(row, COL_ASSERTION))
                .description(cellStr(row, COL_DESCRIPTION))
                .build();
    }

    private int parseStepNum(Row row) {
        String raw = cellStr(row, COL_STEP);
        if (raw == null || raw.isBlank()) return 0;
        try { return Integer.parseInt(raw.trim()); }
        catch (NumberFormatException e) { return 0; }
    }

    // ─── Key-value sheet (Config / TestData) ─────────────────────────────────

    private Map<String, String> readKeyValueSheet(Sheet sheet) {
        Map<String, String> map = new LinkedHashMap<>();
        int last = sheet.getLastRowNum();
        for (int i = 1; i <= last; i++) {
            Row row = sheet.getRow(i);
            if (row == null || isBlankRow(row)) continue;
            String key   = cellStr(row, 0);
            String value = cellStr(row, 1);
            if (key != null && !key.isBlank()) {
                map.put(key.trim(), value != null ? value.trim() : "");
            }
        }
        return map;
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private Workbook open(String filePath) throws IOException {
        return new XSSFWorkbook(new FileInputStream(filePath));
    }

    private Sheet findSheet(Workbook wb, String nameLower) {
        for (Sheet s : wb) {
            if (s.getSheetName().equalsIgnoreCase(nameLower)) return s;
        }
        return null;
    }

    private boolean isReserved(String sheetName) {
        return RESERVED_SHEETS.contains(sheetName.toLowerCase());
    }

    private boolean isBlankRow(Row row) {
        for (int c = 0; c < 8; c++) {
            String v = cellStr(row, c);
            if (v != null && !v.isBlank()) return false;
        }
        return true;
    }

    private String cellStr(Row row, int col) {
        Cell cell = row.getCell(col, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) return null;
        return switch (cell.getCellType()) {
            case STRING  -> blankToNull(cell.getStringCellValue().trim());
            case NUMERIC -> {
                double v = cell.getNumericCellValue();
                yield v == Math.floor(v) ? String.valueOf((long) v) : String.valueOf(v);
            }
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            case FORMULA -> evaluateFormula(cell);
            default      -> null;
        };
    }

    private String evaluateFormula(Cell cell) {
        try { return blankToNull(cell.getStringCellValue().trim()); }
        catch (Exception e) {
            try { double v = cell.getNumericCellValue(); return v == Math.floor(v) ? String.valueOf((long) v) : String.valueOf(v); }
            catch (Exception ex) { return null; }
        }
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    private String upper(String s) {
        return s == null ? null : s.toUpperCase().trim();
    }
}
