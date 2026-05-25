package com.autotest.reporting.listener;

import com.autotest.model.*;

import java.util.List;

/**
 * Observer interface for the full execution lifecycle.
 *
 * All methods are default no-ops so implementors only override what they need.
 *
 * To add a new listener:
 *   1. Implement this interface.
 *   2. Annotate with @Component (and optionally @Order).
 *   Spring auto-discovers it; GenericExecutor fires it automatically.
 */
public interface ExecutionListener {

    // ── Module level ─────────────────────────────────────────────────────────
    default void onModuleStart(String moduleName) {}
    default void onModuleFinish(String moduleName, List<TestCaseResult> results) {}

    // ── TestCase level ────────────────────────────────────────────────────────
    default void onTestCaseStart(TestCase testCase) {}
    default void onTestCaseFinish(TestCaseResult result) {}

    // ── Step level ────────────────────────────────────────────────────────────
    default void onStepStart(TestStep step) {}
    default void onStepPass(StepResult result) {}
    default void onStepFail(StepResult result) {}
    default void onStepSkip(StepResult result) {}

    // ── Summary ───────────────────────────────────────────────────────────────
    default void onExecutionComplete(ExecutionSummary summary) {}
}
