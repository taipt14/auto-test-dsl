package com.autotest.driver;

import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Lazily initialises and manages the WebDriver singleton.
 *
 * {@link #configure(String, boolean)} may be called before the first {@link #getDriver()}
 * to override the application.yml defaults with values from the Excel Config sheet.
 */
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

    /**
     * Overrides browser and headless settings from the Excel Config sheet.
     * Must be called before the first {@link #getDriver()} to take effect.
     */
    public void configure(String browser, boolean headless) {
        if (isDriverInitialized()) {
            log.warn("Driver already initialised — configure() call ignored.");
            return;
        }
        this.browserType = browser;
        this.headless    = headless;
        log.info("DriverManager configured: browser={}, headless={}", browser, headless);
    }

    public WebDriver getDriver() {
        if (driver == null) {
            driver = createDriver();
        }
        return driver;
    }

    public boolean isDriverInitialized() { return driver != null; }

    public void quitDriver() {
        if (driver != null) {
            try { driver.quit(); log.info("WebDriver quit successfully."); }
            catch (Exception e) { log.warn("Error quitting WebDriver: {}", e.getMessage()); }
            finally { driver = null; }
        }
    }

    @Override
    public void destroy() { quitDriver(); }

    // ─────────────────────────────────────────────────────────────────────────

    private WebDriver createDriver() {
        BrowserType browser = BrowserType.valueOf(browserType.toUpperCase().trim());
        log.info("Initialising WebDriver: browser={}, headless={}", browser, headless);
        WebDriver wd = WebDriverFactory.create(browser, headless);
        wd.manage().timeouts().implicitlyWait(Duration.ofSeconds(implicitWaitSeconds));
        wd.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(pageLoadTimeoutSeconds));
        wd.manage().window().maximize();
        log.info("WebDriver ready.");
        return wd;
    }
}
