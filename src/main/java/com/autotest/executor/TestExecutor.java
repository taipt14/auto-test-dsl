package com.autotest.executor;

import com.autotest.context.ExecutionContext;
import com.autotest.model.ExecutionSummary;
import com.autotest.model.TestStep;

import java.util.List;
import java.util.Map;

public interface TestExecutor {

    /**
     * Executes all modules and test cases from the parsed workbook.
     *
     * @param workbook Map&lt;moduleName, Map&lt;tcId, List&lt;TestStep&gt;&gt;&gt;
     * @param context  runtime variables and config from Config/TestData sheets
     * @return full execution summary including per-module and per-TC results
     */
    ExecutionSummary executeAll(Map<String, Map<String, List<TestStep>>> workbook, ExecutionContext context);
}
