package com.autotest.utils;

import com.autotest.driver.DriverManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class WaitUtils {

    private final DriverManager driverManager;

    @Value("${webdriver.explicit.wait:15}")
    private int explicitWaitSeconds;

    public WebElement waitForElementVisible(By locator) {
        return buildWait().until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public WebElement waitForElementClickable(By locator) {
        return buildWait().until(ExpectedConditions.elementToBeClickable(locator));
    }

    public boolean waitForTextPresent(By locator, String text) {
        return buildWait().until(ExpectedConditions.textToBePresentInElementLocated(locator, text));
    }

    public boolean waitForUrlContains(String urlFragment) {
        return buildWait().until(ExpectedConditions.urlContains(urlFragment));
    }

    public boolean waitForElementInvisible(By locator) {
        return buildWait().until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    private WebDriverWait buildWait() {
        WebDriver driver = driverManager.getDriver();
        return new WebDriverWait(driver, Duration.ofSeconds(explicitWaitSeconds));
    }
}
