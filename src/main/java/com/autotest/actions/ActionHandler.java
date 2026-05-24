package com.autotest.actions;

import com.autotest.model.TestStep;

/**
 * Strategy interface for executing a single DSL action.
 *
 * To add a new action:
 * 1. Create a class implementing this interface
 * 2. Annotate it with @Component
 * 3. Return the action name from getActionType()
 * The GenericExecutor will auto-discover and register it.
 */
public interface ActionHandler {

    /**
     * Executes the action described by the given {@link TestStep}.
     * @throws com.autotest.exception.ActionExecutionException on failure
     */
    void execute(TestStep step);

    /**
     * Returns the action type keyword this handler responds to (e.g., "CLICK").
     * Must match the value used in the Excel DSL Action column (case-insensitive).
     */
    String getActionType();
}
