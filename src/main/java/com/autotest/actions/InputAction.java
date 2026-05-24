package com.autotest.actions;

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

    private final LocatorRepository locatorRepository;
    private final WaitUtils waitUtils;

    @Override
    public void execute(TestStep step) {
        String target = step.getTarget();
        String value  = step.getValue();

        if (target == null || target.isBlank()) {
            throw new ActionExecutionException(
                    "INPUT requires a target element in the 'Target' column at step " + step.getStepNumber());
        }
        log.info("Step {}: Inputting '{}' into '{}'", step.getStepNumber(), value, target);

        By locator = locatorRepository.getLocator(target);
        WebElement element = waitUtils.waitForElementVisible(locator);
        element.clear();
        element.sendKeys(value != null ? value : "");
    }

    @Override
    public String getActionType() {
        return "INPUT";
    }
}
