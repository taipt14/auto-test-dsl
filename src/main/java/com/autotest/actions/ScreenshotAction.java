package com.autotest.actions;

import com.autotest.context.ExecutionContext;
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

    private final DriverManager  driverManager;
    private final ScreenshotUtils screenshotUtils;

    @Override
    public String getActionType() { return "SCREENSHOT"; }

    @Override
    public void execute(TestStep step, ExecutionContext context) {
        String name = firstNonBlank(step.getInput(), step.getTarget());
        name = context.resolve(name);
        if (name == null || name.isBlank()) {
            name = step.getTcId() + "_step_" + step.getStep();
        }

        String path = screenshotUtils.takeScreenshot(driverManager.getDriver(), name);
        step.setScreenshotPath(path);
        log.debug("Step {}: SCREENSHOT → {}", step.getStep(), path);
    }

    private String firstNonBlank(String... vals) {
        for (String v : vals) { if (v != null && !v.isBlank()) return v; }
        return null;
    }
}
