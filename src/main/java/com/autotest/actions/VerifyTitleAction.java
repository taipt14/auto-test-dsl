package com.autotest.actions;

import com.autotest.context.ExecutionContext;
import com.autotest.driver.DriverManager;
import com.autotest.engine.AssertionEngine;
import com.autotest.exception.AssertionException;
import com.autotest.model.AssertionType;
import com.autotest.model.TestStep;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class VerifyTitleAction implements ActionHandler {

    private final DriverManager   driverManager;
    private final AssertionEngine assertionEngine;

    @Override
    public String getActionType() { return "VERIFY_TITLE"; }

    @Override
    public void execute(TestStep step, ExecutionContext context) {
        String        expected      = context.resolve(step.getExpected());
        AssertionType assertionType = AssertionType.fromString(step.getAssertion());

        String actual = driverManager.getDriver().getTitle();
        step.setActual(actual);

        AssertionEngine.AssertionResult result = assertionEngine.verify(actual, assertionType, expected);
        log.debug("Step {}: VERIFY_TITLE actual=[{}] expected=[{}] assertion=[{}] → {}",
                step.getStep(), actual, expected, assertionType, result.passed() ? "PASS" : "FAIL");

        if (!result.passed()) throw new AssertionException(result.message());
    }
}
