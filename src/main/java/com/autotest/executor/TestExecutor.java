package com.autotest.executor;

import com.autotest.model.TestCase;
import com.autotest.model.TestCaseResult;

public interface TestExecutor {

    /**
     * Executes all steps in the given {@link TestCase}.
     * Fires {@link com.autotest.reporting.listener.ExecutionListener} events at each lifecycle point.
     * The WebDriver is started lazily and quit in the finally block.
     *
     * @return full execution result including per-step details, timings, and status
     */
    TestCaseResult execute(TestCase testCase);
}
