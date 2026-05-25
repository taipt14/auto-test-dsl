package com.autotest.parser;

import com.autotest.context.ExecutionContext;
import com.autotest.model.TestStep;

import java.util.List;
import java.util.Map;

public interface ExcelParser {

    /**
     * Parses every business sheet in the workbook and groups test steps by module and TC_ID.
     * Config and TestData sheets are automatically excluded.
     *
     * @param filePath absolute or relative path to the .xlsx workbook
     * @return Map&lt;moduleName (sheet), Map&lt;TC_ID, List&lt;TestStep&gt;&gt;&gt; in insertion order
     */
    Map<String, Map<String, List<TestStep>>> parse(String filePath);

    /**
     * Reads the Config and TestData sheets and builds an {@link ExecutionContext}
     * that resolves ${VAR} tokens and exposes runtime config entries.
     */
    ExecutionContext buildExecutionContext(String filePath);
}
