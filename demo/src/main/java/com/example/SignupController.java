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

public class SignupController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Label messageLabel;

    @FXML
    private void handleSignup() throws IOException {
        String username = usernameField.getText();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        // Validation
        if (username.isEmpty() || password.isEmpty()) {
            if (messageLabel != null) {
                messageLabel.setText("Username and password cannot be empty");
            }
            return;
        }

        if (!password.equals(confirmPassword)) {
            if (messageLabel != null) {
                messageLabel.setText("Passwords do not match");
            }
            return;
        }

        // Check if username already exists
        try (Connection conn = DatabaseConnection.getConnection()) {
            // Check for existing username
            String checkQuery = "SELECT username FROM users WHERE username = ?";
            PreparedStatement checkStmt = conn.prepareStatement(checkQuery);
            checkStmt.setString(1, username);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                if (messageLabel != null) {
                    messageLabel.setText("Username already exists");
                }
                return;
            }

            // Insert new user
            String insertQuery = "INSERT INTO users (username, password, email, role) VALUES (?, ?, ?, 'student')";
            PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
            insertStmt.setString(1, username);
            insertStmt.setString(2, password);
            insertStmt.setString(3, username + "@example.com"); // Default email
            insertStmt.executeUpdate();

            if (messageLabel != null) {
                messageLabel.setText("Account created successfully!");
            }

            // Switch to login after successful signup
            App.setRoot("login");

        } catch (SQLException e) {
            e.printStackTrace();
            if (messageLabel != null) {
                messageLabel.setText("Database error: " + e.getMessage());
            }
        }
    }

    @FXML
    private void switchToLogin() throws IOException {
        App.setRoot("login");
    }
}
