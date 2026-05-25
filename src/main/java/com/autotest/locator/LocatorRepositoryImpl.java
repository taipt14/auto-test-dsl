package com.autotest.locator;

import com.autotest.exception.LocatorNotFoundException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads element locators from {@code locators.yaml} on the classpath.
 *
 * YAML format:
 * <pre>
 * username:
 *   type: id
 *   value: user-name
 *
 * btnLogin:
 *   type: xpath
 *   value: //button[@type='submit']
 * </pre>
 *
 * If a target is not in the YAML map the repository tries to parse it as an
 * inline locator expression (e.g. {@code "id=username"}, {@code "css=.btn"}).
 */
@Slf4j
@Component
public class LocatorRepositoryImpl implements LocatorRepository {

    @Value("classpath:locators.yaml")
    private Resource locatorsResource;

    private final Map<String, LocatorDefinition> locatorMap = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() {
        try (InputStream is = locatorsResource.getInputStream()) {
            Yaml yaml = new Yaml();
            Map<String, Map<String, String>> raw = yaml.load(is);

            if (raw != null) {
                raw.forEach((alias, props) -> {
                    try {
                        String typeStr = props.getOrDefault("type", "id");
                        String value   = props.getOrDefault("value", "");
                        locatorMap.put(alias, new LocatorDefinition(LocatorType.fromString(typeStr), value));
                        log.debug("Loaded locator: {} → {}={}", alias, typeStr, value);
                    } catch (Exception e) {
                        log.error("Failed to parse locator '{}': {}", alias, e.getMessage());
                    }
                });
            }
            log.info("LocatorRepository loaded {} locators from locators.yaml", locatorMap.size());
        } catch (IOException e) {
            log.error("Cannot load locators.yaml: {}", e.getMessage());
        }
    }

    @Override
    public By getLocator(String target) {
        if (target == null || target.isBlank()) throw new LocatorNotFoundException("<empty target>");

        LocatorDefinition def = locatorMap.get(target.trim());
        if (def != null) return def.toSeleniumBy();

        // Fallback: inline expression like "id=foo" or "xpath=//div"
        if (target.contains("=")) {
            try { return LocatorDefinition.parse(target).toSeleniumBy(); }
            catch (Exception e) { log.warn("Inline locator parse failed for '{}': {}", target, e.getMessage()); }
        }

        throw new LocatorNotFoundException(target);
    }

    @Override
    public boolean hasLocator(String target) {
        if (target == null || target.isBlank()) return false;
        return locatorMap.containsKey(target.trim()) || target.contains("=");
    }

    @Override
    public void registerLocator(String target, String rawLocator) {
        LocatorDefinition def = LocatorDefinition.parse(rawLocator);
        locatorMap.put(target.trim(), def);
        log.info("Registered runtime locator: {} → {}", target, rawLocator);
    }
}
