package com.autotest.utils;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Utility to generate the sample testcase.xlsx DSL file.
 * Run main() once to create the file, or call generateSampleTestcase() programmatically.
 */
public final class SampleExcelGenerator {

    private SampleExcelGenerator() {}

    public static void main(String[] args) throws IOException {
        String path = "src/main/resources/testdata/testcase.xlsx";
        generateSampleTestcase(path);
        System.out.println("✔ Sample Excel generated at: " + Paths.get(path).toAbsolutePath());
    }

    public static void generateSampleTestcase(String filePath) throws IOException {
        Files.createDirectories(Paths.get(filePath).getParent());

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("TestCase_Login");

            CellStyle headerStyle = buildHeaderStyle(workbook);
            CellStyle dataStyle   = buildDataStyle(workbook);

            // Header row
            createRow(sheet, 0, headerStyle,
                    "Step", "Action", "Target", "Value", "Description");

            // Data rows — OrangeHRM login scenario
            Object[][] rows = {
                {1, "OPEN_URL",     "",              "https://opensource-demo.orangehrmlive.com/web/index.php/auth/login", "Open login page"},
                {2, "INPUT",        "username",      "Admin",             "Enter username"},
                {3, "INPUT",        "password",      "admin123",          "Enter password"},
                {4, "CLICK",        "btnLogin",      "",                  "Click login button"},
                {5, "SCREENSHOT",   "",              "after_login_click", "Take screenshot"},
                {6, "VERIFY_TEXT",  "dashboardHeader","Dashboard",        "Verify dashboard loaded"},
                {7, "SCREENSHOT",   "",              "login_success",     "Screenshot on success"},
            };

            for (int i = 0; i < rows.length; i++) {
                Row row = sheet.createRow(i + 1);
                Object[] cols = rows[i];
                Cell stepCell = row.createCell(0);
                stepCell.setCellValue((Integer) cols[0]);
                stepCell.setCellStyle(dataStyle);

                for (int c = 1; c < cols.length; c++) {
                    Cell cell = row.createCell(c);
                    cell.setCellValue((String) cols[c]);
                    cell.setCellStyle(dataStyle);
                }
            }

            // Auto-size columns
            for (int c = 0; c < 5; c++) {
                sheet.autoSizeColumn(c);
                // Add a little padding
                sheet.setColumnWidth(c, sheet.getColumnWidth(c) + 512);
            }

            try (FileOutputStream fos = new FileOutputStream(filePath)) {
                workbook.write(fos);
            }
        }
    }

    private static void createRow(Sheet sheet, int rowIdx, CellStyle style, String... values) {
        Row row = sheet.createRow(rowIdx);
        for (int i = 0; i < values.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(values[i]);
            cell.setCellStyle(style);
        }
    }

    private static CellStyle buildHeaderStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        setBorders(style, BorderStyle.THIN);
        return style;
    }

    private static CellStyle buildDataStyle(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        setBorders(style, BorderStyle.THIN);
        style.setWrapText(false);
        return style;
    }

    private static void setBorders(CellStyle style, BorderStyle border) {
        style.setBorderTop(border);
        style.setBorderBottom(border);
        style.setBorderLeft(border);
        style.setBorderRight(border);
    }
}
