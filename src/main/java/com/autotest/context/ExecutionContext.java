package com.autotest.context;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ExecutionContext {

    private static final Pattern VAR_PATTERN = Pattern.compile("\\$\\{([^}]+)\\}");

    private final Map<String, String> testData;
    private final Map<String, String> config;

    public ExecutionContext(Map<String, String> testData, Map<String, String> config) {
        this.testData = Collections.unmodifiableMap(new HashMap<>(testData));
        this.config   = Collections.unmodifiableMap(new HashMap<>(config));
    }

    /**
     * Replaces ${KEY} tokens with values from the TestData sheet.
     * Unresolved tokens are left unchanged.
     */
    public String resolve(String value) {
        if (value == null || !value.contains("${")) return value;
        Matcher m = VAR_PATTERN.matcher(value);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String key         = m.group(1);
            String replacement = testData.getOrDefault(key, m.group(0));
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public String getConfig(String key, String defaultValue) {
        return config.getOrDefault(key, defaultValue);
    }

    public String getBaseUrl() {
        return config.getOrDefault("baseUrl", "");
    }

    public Map<String, String> getTestData() { return testData; }
    public Map<String, String> getConfig()   { return config;   }

    public static ExecutionContext empty() {
        return new ExecutionContext(new HashMap<>(), new HashMap<>());
    }
}
