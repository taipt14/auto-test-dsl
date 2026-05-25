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
public class InputAction implements ActionHandler {

    private final DriverManager      driverManager;
    private final LocatorRepository  locatorRepository;
    private final WaitUtils          waitUtils;

    @Override
    public String getActionType() { return "INPUT"; }

    @Override
    public void execute(TestStep step, ExecutionContext context) {
        String target = step.getTarget();
        String value  = context.resolve(step.getInput());   // resolves ${VAR} tokens

        if (target == null || target.isBlank()) {
            throw new ActionExecutionException("INPUT requires a Target element. Step: " + step.getStep());
        }

        By         locator = locatorRepository.getLocator(context.resolve(target));
        WebElement element = waitUtils.waitForElementVisible(driverManager.getDriver(), locator);
        element.clear();
        element.sendKeys(value != null ? value : "");
        log.debug("Step {}: INPUT [{}] → {}", step.getStep(), value, target);
    }
}
