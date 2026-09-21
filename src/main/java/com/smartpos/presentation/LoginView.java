package com.smartpos.presentation;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class LoginView {
    private final StackPane root;

    public interface LoginHandler {
        boolean onLogin(String username, String password);
    }

    public LoginView(LoginHandler loginHandler) {
        Label title = new Label("SmartPOS Pro");
        title.getStyleClass().add("title");

        Label subtitle = new Label("Secure desktop POS with stock conversion");
        subtitle.getStyleClass().add("subtitle");

        Label trust = new Label("Enterprise access for sales, stock, and reporting");
        trust.getStyleClass().add("login-trust");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");

        Label error = new Label();
        error.getStyleClass().add("error-label");

        Button loginButton = new Button("Sign In");
        loginButton.getStyleClass().add("primary-button");

        loginButton.setOnAction(event -> {
            boolean ok = loginHandler.onLogin(usernameField.getText(), passwordField.getText());
            if (!ok) {
                error.setText("Invalid credentials.");
            }
        });

        Label hint = new Label("Default user: admin / admin123");
        hint.getStyleClass().add("hint");

        Label billingTag = new Label("Billing");
        billingTag.getStyleClass().add("login-tag");

        Label stockTag = new Label("Inventory");
        stockTag.getStyleClass().add("login-tag");

        Label analyticsTag = new Label("Analytics");
        analyticsTag.getStyleClass().add("login-tag");

        HBox tags = new HBox(8, billingTag, stockTag, analyticsTag);
        tags.getStyleClass().add("login-tags");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox card = new VBox(12, title, subtitle, trust, usernameField, passwordField, loginButton, error, spacer, hint, tags);
        card.getStyleClass().addAll("card", "login-card");
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(28));
        card.setMaxWidth(400);

        Label heroTitle = new Label("Retail Intelligence,\nBuilt For Speed");
        heroTitle.getStyleClass().add("hero-title");

        Label heroSubtitle = new Label("SmartPOS Pro combines billing, stock conversion, and operational control in one premium desktop workspace.");
        heroSubtitle.getStyleClass().add("hero-subtitle");

        Label heroStatOne = new Label("24/7 control");
        heroStatOne.getStyleClass().add("hero-stat");

        Label heroStatTwo = new Label("Live inventory");
        heroStatTwo.getStyleClass().add("hero-stat");

        Label heroStatThree = new Label("Fast checkout");
        heroStatThree.getStyleClass().add("hero-stat");

        HBox heroStats = new HBox(10, heroStatOne, heroStatTwo, heroStatThree);
        heroStats.getStyleClass().add("hero-stats");

        VBox hero = new VBox(12, heroTitle, heroSubtitle, heroStats);
        hero.getStyleClass().add("login-hero");
        hero.setPrefWidth(420);
        hero.setMaxWidth(420);

        HBox layout = new HBox(20, hero, card);
        layout.getStyleClass().add("login-layout");

        root = new StackPane(layout);
        root.getStyleClass().add("page-bg");
        root.setPadding(new Insets(24));
    }

    public Parent getRoot() {
        return root;
    }
}
