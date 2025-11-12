package com.example;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Label;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Label messageLabel;

    @FXML
    private void handleLogin() throws IOException {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            if (messageLabel != null) {
                messageLabel.setText("Please enter both username and password");
            }
            return;
        }

        // Check against database
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT * FROM users WHERE username = ? AND password = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, username);
            stmt.setString(2, password);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                // Login successful, switch to dashboard
                App.setRoot("dashboard");
                // Note: In a real app, you'd pass the username to the dashboard controller
            } else {
                if (messageLabel != null) {
                    messageLabel.setText("Invalid username or password");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            if (messageLabel != null) {
                messageLabel.setText("Database error: " + e.getMessage());
            }
        }
    }

    @FXML
    private void switchToSignup() throws IOException {
        App.setRoot("signup");
    }
}
