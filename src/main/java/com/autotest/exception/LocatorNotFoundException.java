package com.autotest.exception;

public class LocatorNotFoundException extends RuntimeException {

    public LocatorNotFoundException(String target) {
        super("Locator not found for target: '" + target + "'. " +
              "Register it in locators.properties or use inline format (e.g., id=elementId).");
    }
}
