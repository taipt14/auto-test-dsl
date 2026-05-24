package com.autotest.actions;

import com.autotest.exception.ActionExecutionException;
import com.autotest.model.TestStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WaitAction implements ActionHandler {

    @Override
    public void execute(TestStep step) {
        String value = step.getValue();
        if (value == null || value.isBlank()) {
            throw new ActionExecutionException(
                    "WAIT requires a duration in milliseconds in the 'Value' column at step " + step.getStepNumber());
        }

        long waitMs;
        try {
            waitMs = Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new ActionExecutionException(
                    "WAIT value must be a number (milliseconds), got: '" + value + "' at step " + step.getStepNumber());
        }

        log.info("Step {}: Waiting for {} ms", step.getStepNumber(), waitMs);
        try {
            Thread.sleep(waitMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ActionExecutionException("WAIT interrupted at step " + step.getStepNumber(), e);
        }
    }

    @Override
    public String getActionType() {
        return "WAIT";
    }
}
