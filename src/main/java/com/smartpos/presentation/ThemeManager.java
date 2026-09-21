package com.smartpos.presentation;

import javafx.scene.Scene;

public final class ThemeManager {
    private static final String BASE_STYLESHEET = "/styles/app.css";
    private static final String LIGHT_STYLESHEET = "/styles/theme-light.css";
    private static final String DARK_STYLESHEET = "/styles/theme-dark.css";

    private static Scene activeScene;
    private static ThemeMode currentTheme = ThemeMode.LIGHT;

    private ThemeManager() {
    }

    public static void install(Scene scene) {
        activeScene = scene;
        apply(scene);
    }

    public static void toggle() {
        currentTheme = currentTheme == ThemeMode.LIGHT ? ThemeMode.DARK : ThemeMode.LIGHT;
        if (activeScene != null) {
            apply(activeScene);
        }
    }

    public static void applyTheme(String mode) {
        if (mode == null || mode.isBlank()) {
            return;
        }
        currentTheme = "DARK".equalsIgnoreCase(mode.trim()) ? ThemeMode.DARK : ThemeMode.LIGHT;
        if (activeScene != null) {
            apply(activeScene);
        }
    }

    public static boolean isDarkMode() {
        return currentTheme == ThemeMode.DARK;
    }

    public static String toggleLabel() {
        return isDarkMode() ? "Light Mode" : "Dark Mode";
    }

    private static void apply(Scene scene) {
        if (scene == null) {
            return;
        }
        scene.getStylesheets().setAll(
                resource(BASE_STYLESHEET),
                resource(currentTheme == ThemeMode.LIGHT ? LIGHT_STYLESHEET : DARK_STYLESHEET));
    }

    private static String resource(String path) {
        return ThemeManager.class.getResource(path).toExternalForm();
    }

    private enum ThemeMode {
        LIGHT,
        DARK
    }
}