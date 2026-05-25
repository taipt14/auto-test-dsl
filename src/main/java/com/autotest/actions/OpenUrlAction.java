package com.autotest.actions;

import com.autotest.context.ExecutionContext;
import com.autotest.driver.DriverManager;
import com.autotest.exception.ActionExecutionException;
import com.autotest.model.TestStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OpenUrlAction implements ActionHandler {

    private final DriverManager driverManager;

    @Override
    public String getActionType() { return "OPEN_URL"; }

    @Override
    public void execute(TestStep step, ExecutionContext context) {
        // URL may be in Input column; fall back to Target, then Config baseUrl
        String url = firstNonBlank(step.getInput(), step.getTarget(), context.getBaseUrl());
        url = context.resolve(url);

        if (url == null || url.isBlank()) {
            throw new ActionExecutionException(
                    "OPEN_URL requires a URL in the Input column (or baseUrl in Config sheet). Step: " + step.getStep());
        }

        log.debug("Step {}: OPEN_URL → {}", step.getStep(), url);
        driverManager.getDriver().get(url);
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }
}
