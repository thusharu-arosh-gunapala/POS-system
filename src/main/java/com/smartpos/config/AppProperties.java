package com.smartpos.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppProperties {
    private static final String FILE_NAME = "/application.properties";
    private static final Properties PROPERTIES = load();

    private AppProperties() {
    }

    public static String get(String key) {
        String value = PROPERTIES.getProperty(key);
        if (value == null) {
            throw new IllegalStateException("Missing application property: " + key);
        }
        return value;
    }

    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream stream = AppProperties.class.getResourceAsStream(FILE_NAME)) {
            if (stream == null) {
                throw new IllegalStateException("Cannot find " + FILE_NAME);
            }
            properties.load(stream);
            return properties;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load application.properties", ex);
        }
    }
}
