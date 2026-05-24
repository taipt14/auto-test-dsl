package com.autotest.locator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openqa.selenium.By;

import static org.assertj.core.api.Assertions.*;

class LocatorDefinitionTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
        "id=username,      ID",
        "xpath=//button,   XPATH",
        "css=.my-class,    CSS",
        "name=email,       NAME",
    })
    void parse_shouldDetectLocatorType(String raw, String expectedType) {
        LocatorDefinition def = LocatorDefinition.parse(raw);
        assertThat(def.getType().name()).isEqualTo(expectedType);
    }

    @Test
    void parse_xpathWithEqualsSign_shouldParseCorrectly() {
        LocatorDefinition def = LocatorDefinition.parse("xpath=//button[@type='submit']");
        assertThat(def.getType()).isEqualTo(LocatorType.XPATH);
        assertThat(def.getValue()).isEqualTo("//button[@type='submit']");
    }

    @Test
    void parse_idLocator_shouldReturnById() {
        LocatorDefinition def = LocatorDefinition.parse("id=username");
        By by = def.toSeleniumBy();
        assertThat(by).isNotNull();
        assertThat(by.toString()).contains("username");
    }

    @Test
    void parse_invalidFormat_shouldThrow() {
        assertThatThrownBy(() -> LocatorDefinition.parse("invalidformat"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid locator format");
    }

    @Test
    void parse_emptyValue_shouldThrow() {
        assertThatThrownBy(() -> LocatorDefinition.parse("id="))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cannot be empty");
    }
}
