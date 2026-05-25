package com.autotest.utils;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Generates the sample {@code automation-testcase.xlsx} workbook with:
 *
 * <ul>
 *   <li><b>Login</b> — LOGIN_001 (full OrangeHRM login + verify), LOGIN_002 (logout)</li>
 *   <li><b>Config</b> — browser, baseUrl, headless</li>
 *   <li><b>TestData</b> — ADMIN_USER, ADMIN_PASS, BASE_URL</li>
 * </ul>
 *
 * Each business sheet follows the DSL column layout:
 *   TC_ID | Step | Action | Target | Input | Expected | Assertion | Description
 */
@Component
public class SampleExcelGenerator {

    private static final String[] BUSINESS_HEADER =
            {"TC_ID", "Step", "Action", "Target", "Input", "Expected", "Assertion", "Description"};
    private static final String[] KV_HEADER =
            {"KEY", "VALUE"};

    // ─────────────────────────────────────────────────────────────────────────

    public void generate(String filePath) throws IOException {
        Files.createDirectories(Paths.get(filePath).getParent());

        try (XSSFWorkbook wb = new XSSFWorkbook()) {
            CellStyle hdr  = headerStyle(wb);
            CellStyle data = dataStyle(wb);

            buildLoginSheet(wb, hdr, data);
            buildConfigSheet(wb, hdr, data);
            buildTestDataSheet(wb, hdr, data);

            try (FileOutputStream fos = new FileOutputStream(filePath)) {
                wb.write(fos);
            }
        }
    }

    // ── Login sheet ───────────────────────────────────────────────────────────

    private void buildLoginSheet(XSSFWorkbook wb, CellStyle hdr, CellStyle data) {
        Sheet sheet = wb.createSheet("Login");
        writeHeader(sheet, hdr, BUSINESS_HEADER);

        // TC_ID | Step | Action | Target | Input | Expected | Assertion | Description
        Object[][] rows = {
            // LOGIN_001 — full login flow with TestData variable substitution
            {"LOGIN_001", 1, "OPEN_URL",    "",               "${BASE_URL}",    "",            "",         "Open login page"},
            {"LOGIN_001", 2, "INPUT",       "username",       "${ADMIN_USER}",  "",            "",         "Enter username"},
            {"LOGIN_001", 3, "INPUT",       "password",       "${ADMIN_PASS}",  "",            "",         "Enter password"},
            {"LOGIN_001", 4, "CLICK",       "btnLogin",       "",               "",            "",         "Click Login button"},
            {"LOGIN_001", 5, "SCREENSHOT",  "",               "after_login_click", "",         "",         "Screenshot after login"},
            {"LOGIN_001", 6, "VERIFY_URL",  "",               "",               "/dashboard",  "CONTAINS", "Verify redirect to dashboard"},
            {"LOGIN_001", 7, "VERIFY_TEXT", "dashboardHeader","",               "Dashboard",   "CONTAINS", "Verify dashboard heading"},
            {"LOGIN_001", 8, "SCREENSHOT",  "",               "login_success",  "",            "",         "Screenshot on success"},

            // LOGIN_002 — logout flow
            {"LOGIN_002", 1, "CLICK",       "userMenu",       "",               "",            "",         "Click user dropdown"},
            {"LOGIN_002", 2, "CLICK",       "logoutLink",     "",               "",            "",         "Click Logout"},
            {"LOGIN_002", 3, "VERIFY_URL",  "",               "",               "/auth/login", "CONTAINS", "Verify redirect to login"},
            {"LOGIN_002", 4, "VERIFY_TITLE","",               "",               "OrangeHRM",   "CONTAINS", "Verify page title"},
        };

        writeRows(sheet, data, rows);
        autoSize(sheet, BUSINESS_HEADER.length);
    }

    // ── Config sheet ──────────────────────────────────────────────────────────

    private void buildConfigSheet(XSSFWorkbook wb, CellStyle hdr, CellStyle data) {
        Sheet sheet = wb.createSheet("Config");
        writeHeader(sheet, hdr, KV_HEADER);

        Object[][] rows = {
            {"browser",  "chrome"},
            {"baseUrl",  "https://opensource-demo.orangehrmlive.com"},
            {"headless", "false"},
        };

        writeRows(sheet, data, rows);
        autoSize(sheet, 2);
    }

    // ── TestData sheet ────────────────────────────────────────────────────────

    private void buildTestDataSheet(XSSFWorkbook wb, CellStyle hdr, CellStyle data) {
        Sheet sheet = wb.createSheet("TestData");
        writeHeader(sheet, hdr, KV_HEADER);

        Object[][] rows = {
            {"ADMIN_USER", "Admin"},
            {"ADMIN_PASS", "admin123"},
            {"BASE_URL",   "https://opensource-demo.orangehrmlive.com/web/index.php/auth/login"},
        };

        writeRows(sheet, data, rows);
        autoSize(sheet, 2);
    }

    // ── Shared write helpers ──────────────────────────────────────────────────

    private void writeHeader(Sheet sheet, CellStyle style, String[] headers) {
        Row row = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(style);
        }
    }

    private void writeRows(Sheet sheet, CellStyle style, Object[][] data) {
        for (int r = 0; r < data.length; r++) {
            Row row = sheet.createRow(r + 1);
            Object[] cols = data[r];
            for (int c = 0; c < cols.length; c++) {
                Cell cell = row.createCell(c);
                if (cols[c] instanceof Number num) {
                    cell.setCellValue(num.doubleValue());
                } else {
                    cell.setCellValue(cols[c] != null ? cols[c].toString() : "");
                }
                cell.setCellStyle(style);
            }
        }
    }

    private void autoSize(Sheet sheet, int cols) {
        for (int c = 0; c < cols; c++) {
            sheet.autoSizeColumn(c);
            sheet.setColumnWidth(c, Math.min(sheet.getColumnWidth(c) + 512, 15000));
        }
    }

    // ── Style builders ────────────────────────────────────────────────────────

    private CellStyle headerStyle(Workbook wb) {
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());

        CellStyle s = wb.createCellStyle();
        s.setFont(font);
        s.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        s.setAlignment(HorizontalAlignment.CENTER);
        borders(s);
        return s;
    }

    private CellStyle dataStyle(Workbook wb) {
        CellStyle s = wb.createCellStyle();
        borders(s);
        s.setWrapText(false);
        return s;
    }

    private void borders(CellStyle s) {
        s.setBorderTop(BorderStyle.THIN);
        s.setBorderBottom(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN);
        s.setBorderRight(BorderStyle.THIN);
    }
}
