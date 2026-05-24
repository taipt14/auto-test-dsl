package com.autotest.reporting.listener;

import com.autotest.model.StepResult;
import com.autotest.model.TestCase;
import com.autotest.model.TestCaseResult;
import com.autotest.model.TestStep;

/**
 * Observer interface for test execution lifecycle events.
 *
 * All methods have default no-op implementations so that listeners
 * can override only the events they care about.
 *
 * To add a new listener:
 * 1. Create a class implementing this interface.
 * 2. Annotate it with @Component.
 * 3. Spring auto-discovers it and GenericExecutor fires it automatically.
 */
public interface ExecutionListener {

    default void onTestStart(TestCase testCase) {}

    default void onTestFinish(TestCaseResult result) {}

    default void onStepStart(TestStep step) {}

    default void onStepPass(StepResult result) {}

    default void onStepFail(StepResult result) {}

    default void onStepSkip(StepResult result) {}
}
