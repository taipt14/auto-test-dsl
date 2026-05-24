package com.autotest.actions;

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
    public void execute(TestStep step) {
        String url = step.getValue();
        if (url == null || url.isBlank()) {
            throw new ActionExecutionException(
                    "OPEN_URL requires a URL in the 'Value' column at step " + step.getStepNumber());
        }
        log.info("Step {}: Opening URL '{}'", step.getStepNumber(), url);
        driverManager.getDriver().get(url);
    }

    @Override
    public String getActionType() {
        return "OPEN_URL";
    }
}
