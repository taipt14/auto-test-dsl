package com.autotest.locator;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.openqa.selenium.By;

@Data
@AllArgsConstructor
public class LocatorDefinition {

    private LocatorType type;
    private String value;

    public By toSeleniumBy() {
        return switch (type) {
            case ID                 -> By.id(value);
            case XPATH              -> By.xpath(value);
            case CSS                -> By.cssSelector(value);
            case NAME               -> By.name(value);
            case CLASS              -> By.className(value);
            case TAG                -> By.tagName(value);
            case LINK_TEXT          -> By.linkText(value);
            case PARTIAL_LINK_TEXT  -> By.partialLinkText(value);
        };
    }

    /**
     * Parses a raw locator string in the format "type=value".
     * Examples: "id=username", "xpath=//button[@type='submit']", "css=.my-class"
     */
    public static LocatorDefinition parse(String rawLocator) {
        int separatorIndex = rawLocator.indexOf('=');
        if (separatorIndex == -1 || separatorIndex == 0) {
            throw new IllegalArgumentException(
                    "Invalid locator format: '" + rawLocator + "'. Expected: type=value (e.g., id=username)");
        }
        String typePart  = rawLocator.substring(0, separatorIndex).trim();
        String valuePart = rawLocator.substring(separatorIndex + 1).trim();

        if (valuePart.isEmpty()) {
            throw new IllegalArgumentException("Locator value cannot be empty in: '" + rawLocator + "'");
        }
        return new LocatorDefinition(LocatorType.fromString(typePart), valuePart);
    }
}
