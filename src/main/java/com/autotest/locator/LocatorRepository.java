package com.autotest.locator;

import org.openqa.selenium.By;

public interface LocatorRepository {

    /**
     * Returns the Selenium {@link By} locator for the given target name.
     * Target can be a registered name (from locators.properties) or an inline
     * locator expression (e.g., "id=username", "xpath=//button").
     */
    By getLocator(String target);

    boolean hasLocator(String target);

    /**
     * Registers a new locator at runtime.
     * @param target     element alias (e.g., "loginButton")
     * @param rawLocator locator expression (e.g., "xpath=//button[@type='submit']")
     */
    void registerLocator(String target, String rawLocator);
}
