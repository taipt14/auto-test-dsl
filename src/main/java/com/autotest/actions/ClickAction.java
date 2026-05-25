package com.autotest.actions;

import com.autotest.context.ExecutionContext;
import com.autotest.driver.DriverManager;
import com.autotest.exception.ActionExecutionException;
import com.autotest.locator.LocatorRepository;
import com.autotest.model.TestStep;
import com.autotest.utils.WaitUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ClickAction implements ActionHandler {

    private final DriverManager      driverManager;
    private final LocatorRepository  locatorRepository;
    private final WaitUtils          waitUtils;

    @Override
    public String getActionType() { return "CLICK"; }

    @Override
    public void execute(TestStep step, ExecutionContext context) {
        String target = context.resolve(step.getTarget());
        if (target == null || target.isBlank()) {
            throw new ActionExecutionException("CLICK requires a Target element. Step: " + step.getStep());
        }

        By         locator = locatorRepository.getLocator(target);
        WebElement element = waitUtils.waitForElementClickable(driverManager.getDriver(), locator);
        element.click();
        log.debug("Step {}: CLICK → {}", step.getStep(), target);
    }
}
