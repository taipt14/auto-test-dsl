package com.autotest.actions;

import com.autotest.context.ExecutionContext;
import com.autotest.driver.DriverManager;
import com.autotest.engine.AssertionEngine;
import com.autotest.exception.AssertionException;
import com.autotest.locator.LocatorRepository;
import com.autotest.model.AssertionType;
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

    private final DriverManager      driverManager;
    private final LocatorRepository  locatorRepository;
    private final WaitUtils          waitUtils;
    private final AssertionEngine    assertionEngine;

    @Override
    public String getActionType() { return "VERIFY_TEXT"; }

    @Override
    public void execute(TestStep step, ExecutionContext context) {
        String         target        = step.getTarget();
        String         expected      = context.resolve(step.getExpected());
        AssertionType  assertionType = AssertionType.fromString(step.getAssertion());

        By         locator = locatorRepository.getLocator(context.resolve(target));
        WebElement element = waitUtils.waitForElementVisible(driverManager.getDriver(), locator);
        String     actual  = element.getText().trim();

        step.setActual(actual);
        AssertionEngine.AssertionResult result = assertionEngine.verify(actual, assertionType, expected);
        log.debug("Step {}: VERIFY_TEXT [{}] actual=[{}] expected=[{}] assertion=[{}] → {}",
                step.getStep(), target, actual, expected, assertionType, result.passed() ? "PASS" : "FAIL");

        if (!result.passed()) throw new AssertionException(result.message());
    }
}
