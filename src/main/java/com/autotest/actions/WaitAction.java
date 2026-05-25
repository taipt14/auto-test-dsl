package com.autotest.actions;

import com.autotest.context.ExecutionContext;
import com.autotest.exception.ActionExecutionException;
import com.autotest.model.TestStep;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class WaitAction implements ActionHandler {

    @Override
    public String getActionType() { return "WAIT"; }

    @Override
    public void execute(TestStep step, ExecutionContext context) {
        String raw = firstNonBlank(step.getInput(), step.getTarget());
        if (raw == null) {
            throw new ActionExecutionException("WAIT requires a millisecond value in Input or Target. Step: " + step.getStep());
        }

        long ms;
        try { ms = Long.parseLong(raw.trim()); }
        catch (NumberFormatException e) {
            throw new ActionExecutionException("WAIT value must be numeric (ms), got: '" + raw + "'. Step: " + step.getStep());
        }

        log.debug("Step {}: WAIT {}ms", step.getStep(), ms);
        try { Thread.sleep(ms); }
        catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ActionExecutionException("WAIT interrupted at step " + step.getStep(), e);
        }
    }

    private String firstNonBlank(String... vals) {
        for (String v : vals) { if (v != null && !v.isBlank()) return v; }
        return null;
    }
}
