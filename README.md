# DLS Auto Test Framework

**Excel → DSL → Generic Executor** — A keyword-driven Selenium automation framework built with Spring Boot.

---

## Architecture Overview

```
testcase.xlsx
     │
     ▼
ExcelParser           ← Reads Excel, produces List<TestStep> (the DSL)
     │
     ▼
TestCase (DSL)        ← Pure data model: stepNumber, action, target, value, description
     │
     ▼
GenericExecutor       ← Loops over steps, dispatches each to the matching ActionHandler
     │
     ├── OPEN_URL    → OpenUrlAction
     ├── CLICK       → ClickAction
     ├── INPUT       → InputAction
     ├── VERIFY_TEXT → VerifyTextAction
     ├── WAIT        → WaitAction
     └── SCREENSHOT  → ScreenshotAction
```

**Key Design Patterns:**
- **Strategy Pattern** — Each action is an independent `ActionHandler`. New actions are auto-discovered by Spring.
- **Factory Pattern** — `WebDriverFactory` creates browser instances by type.
- **Repository Pattern** — `LocatorRepository` decouples element lookup from action logic.
- **Command Pattern** — Each `TestStep` is a self-contained command.

---

## Project Structure

```
src/main/java/com/autotest/
├── AutoTestApplication.java     ← Spring Boot entry point
├── runner/
│   └── TestSuiteRunner.java     ← CommandLineRunner: loads Excel → executes
├── model/
│   ├── TestStep.java            ← DSL unit (one Excel row)
│   ├── TestCase.java            ← Collection of TestSteps
│   ├── StepResult.java          ← Result per step
│   └── ExecutionResult.java     ← Full test case result
├── parser/
│   ├── ExcelParser.java         ← Interface
│   └── ExcelParserImpl.java     ← Apache POI implementation
├── executor/
│   ├── TestExecutor.java        ← Interface
│   └── GenericExecutor.java     ← Strategy dispatcher
├── actions/
│   ├── ActionHandler.java       ← Strategy interface
│   ├── OpenUrlAction.java
│   ├── ClickAction.java
│   ├── InputAction.java
│   ├── VerifyTextAction.java
│   ├── WaitAction.java
│   └── ScreenshotAction.java
├── locator/
│   ├── LocatorRepository.java   ← Interface
│   ├── LocatorRepositoryImpl.java ← Reads locators.properties
│   ├── LocatorDefinition.java   ← Parses "type=value" format
│   └── LocatorType.java         ← Enum: ID, XPATH, CSS, NAME, ...
├── driver/
│   ├── DriverManager.java       ← Spring singleton, lazy WebDriver init
│   ├── WebDriverFactory.java    ← Factory for Chrome/Firefox/Edge
│   └── BrowserType.java
├── exception/
│   ├── ActionExecutionException.java
│   ├── LocatorNotFoundException.java
│   └── ExcelParseException.java
└── utils/
    ├── WaitUtils.java           ← Explicit waits (ExpectedConditions)
    ├── ScreenshotUtils.java     ← PNG capture to target/screenshots/
    └── SampleExcelGenerator.java ← Generates testcase.xlsx on first run

src/main/resources/
├── application.yml              ← All configuration
├── locators.properties          ← Element alias → locator mapping
└── testdata/
    └── testcase.xlsx            ← Auto-generated on first run
```

---

## Prerequisites

| Tool | Version |
|------|---------|
| Java | 17+ |
| Maven | 3.8+ |
| Google Chrome | Latest |

> **Selenium Manager** (bundled in Selenium 4.6+) automatically downloads the matching ChromeDriver. No manual ChromeDriver setup needed.

---

## Getting Started

### 1. Clone / open the project

```bash
cd dls-project
```

### 2. Generate sample test data (first run only)

The framework auto-generates `testcase.xlsx` if it doesn't exist when you run the app.
You can also generate it manually:

```bash
mvn compile exec:java -Dexec.mainClass="com.autotest.utils.SampleExcelGenerator"
```

### 3. Run tests

```bash
# Run JUnit unit tests
mvn test

# Run the full automation (launches Chrome)
mvn spring-boot:run

# Run headless (no browser window, for CI/CD)
mvn spring-boot:run -Dspring-boot.run.arguments="--webdriver.headless=true"
```

### 4. Run against a different Excel file

```bash
mvn spring-boot:run -Dspring-boot.run.arguments="--testcase.file.path=C:/tests/my_testcase.xlsx"
```

---

## Excel DSL Format

Your test case Excel file must have **exactly these column headers** in row 1:

| Step | Action | Target | Value | Description |
|------|--------|--------|-------|-------------|
| 1 | OPEN_URL | | https://example.com | Open the application |
| 2 | INPUT | username | Admin | Enter username |
| 3 | INPUT | password | admin123 | Enter password |
| 4 | CLICK | btnLogin | | Click login |
| 5 | WAIT | | 2000 | Wait 2 seconds |
| 6 | VERIFY_TEXT | dashboardHeader | Dashboard | Verify logged in |
| 7 | SCREENSHOT | | after_login | Capture screenshot |

### Column Rules

| Column | Required | Notes |
|--------|----------|-------|
| Step | No | Auto-numbered if empty |
| Action | **Yes** | Case-insensitive. See supported actions below. |
| Target | Depends | Required for CLICK, INPUT, VERIFY_TEXT |
| Value | Depends | Required for OPEN_URL, INPUT, WAIT |
| Description | No | Human-readable note, not executed |

### Supported Actions

| Action | Target | Value | Description |
|--------|--------|-------|-------------|
| `OPEN_URL` | — | URL string | Navigates browser to the URL |
| `CLICK` | Element alias | — | Waits for element clickable, then clicks |
| `INPUT` | Element alias | Text to type | Clears field and types value |
| `VERIFY_TEXT` | Element alias | Expected text | Asserts element text contains value |
| `WAIT` | — | Milliseconds (e.g., 2000) | Pauses execution |
| `SCREENSHOT` | — | File name (optional) | Saves PNG to `target/screenshots/` |

---

## Locator Repository

Element aliases used in the `Target` column are defined in:

```
src/main/resources/locators.properties
```

### Format

```properties
# elementAlias=locatorType=locatorValue
username=id=username
password=id=password
btnLogin=xpath=//button[@type='submit']
dashboardHeader=xpath=//h6[contains(@class,'oxd-topbar-header-breadcrumb')]
alertMessage=css=.oxd-alert-content-text
```

### Supported Locator Types

| Key | Selenium Equivalent |
|-----|---------------------|
| `id` | `By.id()` |
| `xpath` | `By.xpath()` |
| `css` | `By.cssSelector()` |
| `name` | `By.name()` |
| `class` | `By.className()` |
| `tag` | `By.tagName()` |
| `linktext` | `By.linkText()` |
| `partiallinktext` | `By.partialLinkText()` |

### Inline Locators (No Registration Needed)

You can use locator expressions directly in the `Target` column without registering them:

```
| 4 | CLICK | xpath=//button[@id='confirm'] | | Click confirm |
| 5 | VERIFY_TEXT | css=.success-banner | Welcome | Verify |
```

---

## Configuration Reference

`src/main/resources/application.yml`

```yaml
webdriver:
  browser: CHROME         # CHROME | FIREFOX | EDGE
  headless: false         # true = no browser window
  implicit.wait: 10       # seconds — fallback wait for elements
  explicit.wait: 15       # seconds — WebDriverWait timeout
  page.load.timeout: 30   # seconds

testcase:
  file.path: src/main/resources/testdata/testcase.xlsx

screenshot:
  output.dir: target/screenshots
```

---

## How to Add a New Action

**Example: Adding a `SELECT_DROPDOWN` action**

### Step 1 — Create the handler class

```java
// src/main/java/com/autotest/actions/SelectDropdownAction.java
package com.autotest.actions;

import com.autotest.exception.ActionExecutionException;
import com.autotest.locator.LocatorRepository;
import com.autotest.model.TestStep;
import com.autotest.utils.WaitUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SelectDropdownAction implements ActionHandler {

    private final LocatorRepository locatorRepository;
    private final WaitUtils waitUtils;

    @Override
    public void execute(TestStep step) {
        By locator = locatorRepository.getLocator(step.getTarget());
        WebElement element = waitUtils.waitForElementVisible(locator);
        new Select(element).selectByVisibleText(step.getValue());
        log.info("Step {}: Selected '{}' in dropdown '{}'",
                step.getStepNumber(), step.getValue(), step.getTarget());
    }

    @Override
    public String getActionType() {
        return "SELECT_DROPDOWN";  // keyword used in Excel DSL
    }
}
```

### Step 2 — Use it in Excel

```
| 5 | SELECT_DROPDOWN | countryDropdown | Vietnam | Select country |
```

### Step 3 — Register the element (if not inline)

```properties
# locators.properties
countryDropdown=id=country
```

That's it. No changes to `GenericExecutor` or any other class.

---

## How to Add a New Locator

Simply add a line to `src/main/resources/locators.properties`:

```properties
# Format: alias=type=value
myButton=xpath=//button[contains(text(),'Submit')]
profileIcon=css=.user-avatar-img
searchBox=name=q
```

Then use the alias in the Excel `Target` column:
```
| 3 | CLICK | myButton | | Click submit |
```

---

## How to Add a New DSL Keyword (Action Type)

A DSL keyword IS an action. Adding a keyword = adding an `ActionHandler` (see above).

To add multiple variants of an action, create multiple handler classes or add alias mapping in `GenericExecutor` (extend it for this).

---

## How to Extend for Other Frameworks

### Adding Playwright Support

1. Create a `PlaywrightDriverManager` bean.
2. Create `PlaywrightClickAction`, `PlaywrightInputAction`, etc., implementing `ActionHandler`.
3. Use Spring profiles to switch:

```yaml
# application-playwright.yml
spring.profiles.active: playwright
```

```java
@Component
@Profile("playwright")
public class PlaywrightClickAction implements ActionHandler { ... }

@Component
@Profile("!playwright")
public class ClickAction implements ActionHandler { ... }
```

### Adding API Testing

Create `ApiCallAction` and `VerifyResponseAction` handlers:
```
| 1 | API_CALL    | | POST:/api/login | body={"user":"admin"} |
| 2 | VERIFY_JSON | $.token | non-empty | Assert token present |
```

### Adding Database Validation

```
| 5 | DB_QUERY   | | SELECT count(*) FROM users WHERE email='test@x.com' | |
| 6 | VERIFY_DB  | | 1 | Assert user exists |
```

---

## Running in CI/CD

```yaml
# GitHub Actions example
- name: Run automation tests
  run: mvn spring-boot:run -Dspring-boot.run.arguments="--webdriver.headless=true"
```

---

## Viewing Results

- **Console logs** — detailed step-by-step execution with PASSED/FAILED status
- **Screenshots** — saved to `target/screenshots/` (including auto-screenshots on failure)
- **Exit code** — `0` for pass, `1` for failure (CI-friendly)

---

## Troubleshooting

| Problem | Solution |
|---------|----------|
| `LocatorNotFoundException` | Add the element to `locators.properties` or use inline `id=...` format |
| ChromeDriver version mismatch | Update Chrome to latest; Selenium Manager handles the rest |
| `ActionExecutionException: No handler` | Check the action name in Excel matches `getActionType()` exactly (case-insensitive) |
| Timeout on element | Increase `webdriver.explicit.wait` in `application.yml` |
| Test runs but browser closes immediately | Set `webdriver.headless=false` to see what's happening |
