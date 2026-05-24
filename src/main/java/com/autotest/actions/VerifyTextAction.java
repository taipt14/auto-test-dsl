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
public class VerifyTextAction implements ActionHandler {

    private final LocatorRepository locatorRepository;
    private final WaitUtils waitUtils;

    @Override
    public void execute(TestStep step) {
        String target       = step.getTarget();
        String expectedText = step.getValue();

        if (target == null || target.isBlank()) {
            throw new ActionExecutionException(
                    "VERIFY_TEXT requires a target element at step " + step.getStepNumber());
        }
        if (expectedText == null) {
            throw new ActionExecutionException(
                    "VERIFY_TEXT requires expected text in the 'Value' column at step " + step.getStepNumber());
        }

        log.info("Step {}: Verifying target '{}' contains text '{}'",
                step.getStepNumber(), target, expectedText);

        By locator = locatorRepository.getLocator(target);
        WebElement element = waitUtils.waitForElementVisible(locator);
        String actualText = element.getText().trim();

        if (!actualText.contains(expectedText)) {
            throw new ActionExecutionException(String.format(
                    "VERIFY_TEXT failed at step %d — expected to contain: '%s', actual: '%s'",
                    step.getStepNumber(), expectedText, actualText));
        }

        log.info("Step {}: VERIFY_TEXT passed — expected='{}', actual='{}'",
                step.getStepNumber(), expectedText, actualText);
    }

    @Override
    public String getActionType() {
        return "VERIFY_TEXT";
    }
}
