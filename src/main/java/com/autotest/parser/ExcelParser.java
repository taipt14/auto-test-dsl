package com.autotest.parser;

import com.autotest.model.TestCase;

import java.io.InputStream;

public interface ExcelParser {

    /**
     * Parses an Excel InputStream into a {@link TestCase}.
     * The first row is treated as a header and skipped.
     */
    TestCase parse(InputStream inputStream, String testCaseName);

    /**
     * Convenience method that reads a file from the given path and parses it.
     */
    TestCase parseFromFile(String filePath);
}
