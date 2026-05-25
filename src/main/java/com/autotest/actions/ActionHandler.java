package com.autotest.actions;

import com.autotest.context.ExecutionContext;
import com.autotest.model.TestStep;

/**
 * Strategy interface for a single DSL action.
 *
 * To add a new action:
 *   1. Create a class implementing this interface.
 *   2. Annotate it with @Component.
 *   3. Return the action keyword from {@link #getActionType()} (e.g. "MY_ACTION").
 * The GenericExecutor auto-discovers and registers it — no other changes needed.
 *
 * Implementations may mutate {@code step.actual}, {@code step.screenshotPath} to
 * surface runtime values that the executor copies into the StepResult.
 */
public interface ActionHandler {

    String getActionType();

    void execute(TestStep step, ExecutionContext context);
}
