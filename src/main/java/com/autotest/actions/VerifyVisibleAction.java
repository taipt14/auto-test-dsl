package com.autotest.actions;

import com.autotest.context.ExecutionContext;
import com.autotest.driver.DriverManager;
import com.autotest.engine.AssertionEngine;
import com.autotest.exception.ActionExecutionException;
import com.autotest.exception.AssertionException;
import com.autotest.locator.LocatorRepository;
import com.autotest.model.AssertionType;
import com.autotest.model.TestStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebElement;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class VerifyVisibleAction implements ActionHandler {

    private final DriverManager     driverManager;
    private final LocatorRepository locatorRepository;
    private final AssertionEngine   assertionEngine;

    @Override
    public String getActionType() { return "VERIFY_VISIBLE"; }

    @Override
    public void execute(TestStep step, ExecutionContext context) {
        String target = context.resolve(step.getTarget());
        if (target == null || target.isBlank()) {
            throw new ActionExecutionException("VERIFY_VISIBLE requires a Target element. Step: " + step.getStep());
        }

        AssertionType assertionType = AssertionType.fromString(step.getAssertion());
        String        expected      = step.getExpected() != null ? step.getExpected().trim() : "true";
        if (expected.isBlank()) expected = "true";

        By     locator = locatorRepository.getLocator(target);
        String actual  = String.valueOf(isVisible(locator));
        step.setActual(actual);

        AssertionEngine.AssertionResult result = assertionEngine.verify(actual, assertionType, expected);
        log.debug("Step {}: VERIFY_VISIBLE [{}] visible=[{}] expected=[{}] → {}",
                step.getStep(), target, actual, expected, result.passed() ? "PASS" : "FAIL");

        if (!result.passed()) throw new AssertionException(result.message());
    }

    private boolean isVisible(By locator) {
        try {
            WebElement el = driverManager.getDriver().findElement(locator);
            return el.isDisplayed();
        } catch (NoSuchElementException e) {
            return false;
        }
    }
}
