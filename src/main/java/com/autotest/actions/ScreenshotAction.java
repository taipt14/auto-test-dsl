package com.autotest.actions;

import com.autotest.driver.DriverManager;
import com.autotest.model.TestStep;
import com.autotest.utils.ScreenshotUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScreenshotAction implements ActionHandler {

    private final DriverManager driverManager;
    private final ScreenshotUtils screenshotUtils;

    @Override
    public void execute(TestStep step) {
        String fileName = (step.getValue() != null && !step.getValue().isBlank())
                ? step.getValue()
                : "screenshot_step_" + step.getStepNumber();

        log.info("Step {}: Taking screenshot '{}'", step.getStepNumber(), fileName);
        String savedPath = screenshotUtils.takeScreenshot(driverManager.getDriver(), fileName);
        log.info("Step {}: Screenshot saved to '{}'", step.getStepNumber(), savedPath);
    }

    @Override
    public String getActionType() {
        return "SCREENSHOT";
    }
}
