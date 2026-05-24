package com.autotest.locator;

import com.autotest.exception.LocatorNotFoundException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.By;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class LocatorRepositoryImpl implements LocatorRepository {

    @Value("classpath:locators.properties")
    private Resource locatorsResource;

    private final Map<String, LocatorDefinition> locatorMap = new ConcurrentHashMap<>();

    @PostConstruct
    public void init() throws IOException {
        Properties props = new Properties();
        props.load(locatorsResource.getInputStream());

        props.forEach((key, value) -> {
            String alias      = key.toString().trim();
            String rawLocator = value.toString().trim();
            try {
                locatorMap.put(alias, LocatorDefinition.parse(rawLocator));
                log.debug("Registered locator: {} -> {}", alias, rawLocator);
            } catch (Exception e) {
                log.error("Failed to parse locator '{}={}': {}", alias, rawLocator, e.getMessage());
            }
        });

        log.info("LocatorRepository loaded {} locators from locators.properties", locatorMap.size());
    }

    @Override
    public By getLocator(String target) {
        if (target == null || target.isBlank()) {
            throw new LocatorNotFoundException("<empty>");
        }

        // 1. Check registered aliases first
        LocatorDefinition definition = locatorMap.get(target.trim());
        if (definition != null) {
            return definition.toSeleniumBy();
        }

        // 2. Support inline locator expressions: "id=elementId", "xpath=//div"
        if (target.contains("=")) {
            try {
                return LocatorDefinition.parse(target).toSeleniumBy();
            } catch (Exception e) {
                log.warn("Inline locator parse failed for '{}': {}", target, e.getMessage());
            }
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
        log.info("Registered runtime locator: {} -> {}", target, rawLocator);
    }
}
