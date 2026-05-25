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

    // ─── Driver-explicit API (preferred — actions pass their driver) ──────────

    public WebElement waitForElementVisible(WebDriver driver, By locator) {
        return wait(driver).until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public WebElement waitForElementClickable(WebDriver driver, By locator) {
        return wait(driver).until(ExpectedConditions.elementToBeClickable(locator));
    }

    public boolean waitForTextPresent(WebDriver driver, By locator, String text) {
        return wait(driver).until(ExpectedConditions.textToBePresentInElementLocated(locator, text));
    }

    public boolean waitForUrlContains(WebDriver driver, String urlFragment) {
        return wait(driver).until(ExpectedConditions.urlContains(urlFragment));
    }

    public boolean waitForElementInvisible(WebDriver driver, By locator) {
        return wait(driver).until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    // ─── Legacy convenience methods (resolve driver from DriverManager) ───────

    public WebElement waitForElementVisible(By locator) {
        return waitForElementVisible(driverManager.getDriver(), locator);
    }

    public WebElement waitForElementClickable(By locator) {
        return waitForElementClickable(driverManager.getDriver(), locator);
    }

    // ─────────────────────────────────────────────────────────────────────────

    private WebDriverWait wait(WebDriver driver) {
        return new WebDriverWait(driver, Duration.ofSeconds(explicitWaitSeconds));
    }
}
