package com.autotest.driver;

import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Component
public class DriverManager implements DisposableBean {

    @Value("${webdriver.browser:CHROME}")
    private String browserType;

    @Value("${webdriver.headless:false}")
    private boolean headless;

    @Value("${webdriver.implicit.wait:10}")
    private int implicitWaitSeconds;

    @Value("${webdriver.page.load.timeout:30}")
    private int pageLoadTimeoutSeconds;

    private WebDriver driver;

    public WebDriver getDriver() {
        if (driver == null) {
            driver = createDriver();
        }
        return driver;
    }

    private WebDriver createDriver() {
        BrowserType browser = BrowserType.valueOf(browserType.toUpperCase().trim());
        log.info("Initializing WebDriver: browser={}, headless={}", browser, headless);

        WebDriver newDriver = WebDriverFactory.create(browser, headless);
        newDriver.manage().timeouts().implicitlyWait(Duration.ofSeconds(implicitWaitSeconds));
        newDriver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(pageLoadTimeoutSeconds));
        newDriver.manage().window().maximize();

        log.info("WebDriver initialized successfully");
        return newDriver;
    }

    public boolean isDriverInitialized() {
        return driver != null;
    }

    public void quitDriver() {
        if (driver != null) {
            try {
                driver.quit();
                log.info("WebDriver quit successfully");
            } catch (Exception e) {
                log.warn("Error while quitting WebDriver: {}", e.getMessage());
            } finally {
                driver = null;
            }
        }
    }

    @Override
    public void destroy() {
        quitDriver();
    }
}
