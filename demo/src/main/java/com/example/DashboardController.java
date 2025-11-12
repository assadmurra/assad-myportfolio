package com.example;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.geometry.Insets;

import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.HashMap;
import java.util.Map;

public class DashboardController {

    @FXML
    private Label welcomeLabel;

    @FXML
    private Button viewTablesButton;

    @FXML
    private ChoiceBox<String> tableChoiceBox;

    @FXML
    private TableView<ObservableList<String>> tableView;

    @FXML
    private HBox crudButtonsBox;

    @FXML
    private Button insertButton;

    @FXML
    private Button updateButton;

    @FXML
    private Button deleteButton;

    private List<String> tableNames = List.of("publisher", "book", "author", "borrower", "sale", "loan");
    private String currentTable;
    private List<String> currentColumnNames = new ArrayList<>();
    private List<String> currentColumnTypes = new ArrayList<>();

    @FXML
    private void initialize() {
        tableChoiceBox.setItems(FXCollections.observableArrayList(tableNames));
        tableChoiceBox.setOnAction(event -> loadTableData(tableChoiceBox.getValue()));
        
        // Add selection listener to enable/disable Update and Delete buttons
        tableView.getSelectionModel().selectedItemProperty().addListener((obs, oldSelection, newSelection) -> {
            boolean hasSelection = newSelection != null;
            updateButton.setDisable(!hasSelection);
            deleteButton.setDisable(!hasSelection);
        });
    }

    @FXML
    private void showTableSelector() {
        tableChoiceBox.setVisible(true);
        tableView.setVisible(true);
        crudButtonsBox.setVisible(true);
    }

    @FXML
    private void goBackToLogin() throws IOException {
        App.setRoot("login");
    }

    public void setUsername(String username) {
        if (welcomeLabel != null) {
            welcomeLabel.setText("Welcome, " + username + "!");
        }
    }

    private void loadTableData(String tableName) {
        if (tableName == null || tableName.isEmpty()) return;

        currentTable = tableName;
        tableView.getColumns().clear();
        tableView.getItems().clear();
        currentColumnNames.clear();
        currentColumnTypes.clear();

        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM " + tableName)) {

            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            // Create columns and store metadata
            for (int i = 1; i <= columnCount; i++) {
                final int colIndex = i - 1;
                String columnName = metaData.getColumnName(i);
                String columnType = metaData.getColumnTypeName(i);
                
                currentColumnNames.add(columnName);
                currentColumnTypes.add(columnType);
                
                TableColumn<ObservableList<String>, String> column = new TableColumn<>(columnName);
                column.setCellValueFactory(param -> new javafx.beans.property.SimpleStringProperty(param.getValue().get(colIndex)));
                tableView.getColumns().add(column);
            }

            // Populate data
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            while (rs.next()) {
                ObservableList<String> row = FXCollections.observableArrayList();
                for (int i = 1; i <= columnCount; i++) {
                    row.add(rs.getString(i));
                }
                data.add(row);
            }
            tableView.setItems(data);

        } catch (SQLException e) {
            e.printStackTrace();
            showError("Database Error", "Error loading table data", e.getMessage());
        }
    }

    @FXML
    private void handleInsert() {
        if (currentTable == null) return;

        Dialog<Map<String, String>> dialog = createInputDialog("Insert New Record", false);
        Optional<Map<String, String>> result = dialog.showAndWait();

        result.ifPresent(values -> {
            try {
                insertRecord(values);
                loadTableData(currentTable);
                showInfo("Success", "Record inserted successfully!");
            } catch (SQLException e) {
                showError("Insert Error", "Failed to insert record", e.getMessage());
            }
        });
    }

    @FXML
    private void handleUpdate() {
        ObservableList<String> selectedRow = tableView.getSelectionModel().getSelectedItem();
        if (selectedRow == null || currentTable == null) return;

        Dialog<Map<String, String>> dialog = createInputDialog("Update Record", true);
        
        // Pre-fill with current values
        GridPane grid = (GridPane) dialog.getDialogPane().getContent();
        for (int i = 0; i < currentColumnNames.size(); i++) {
            TextField textField = (TextField) grid.getChildren().get(i * 2 + 1);
            textField.setText(selectedRow.get(i));
        }

        Optional<Map<String, String>> result = dialog.showAndWait();

        result.ifPresent(values -> {
            try {
                updateRecord(selectedRow.get(0), values);
                loadTableData(currentTable);
                showInfo("Success", "Record updated successfully!");
            } catch (SQLException e) {
                showError("Update Error", "Failed to update record", e.getMessage());
            }
        });
    }

    @FXML
    private void handleDelete() {
        ObservableList<String> selectedRow = tableView.getSelectionModel().getSelectedItem();
        if (selectedRow == null || currentTable == null) return;

        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Delete");
        confirmAlert.setHeaderText("Delete Record");
        confirmAlert.setContentText("Are you sure you want to delete this record?");

        Optional<ButtonType> result = confirmAlert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                deleteRecord(selectedRow.get(0));
                loadTableData(currentTable);
                showInfo("Success", "Record deleted successfully!");
            } catch (SQLException e) {
                showError("Delete Error", "Failed to delete record", e.getMessage());
            }
        }
    }

    private Dialog<Map<String, String>> createInputDialog(String title, boolean isUpdate) {
        Dialog<Map<String, String>> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText("Enter values for " + currentTable);

        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));

        List<TextField> textFields = new ArrayList<>();

        for (int i = 0; i < currentColumnNames.size(); i++) {
            String columnName = currentColumnNames.get(i);
            Label label = new Label(columnName + ":");
            TextField textField = new TextField();
            textField.setPromptText(currentColumnTypes.get(i));
            
            // Disable primary key field for insert (auto-increment)
            if (i == 0 && !isUpdate) {
                textField.setDisable(true);
                textField.setText("AUTO");
            }
            
            grid.add(label, 0, i);
            grid.add(textField, 1, i);
            textFields.add(textField);
        }

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                Map<String, String> values = new HashMap<>();
                for (int i = 0; i < currentColumnNames.size(); i++) {
                    values.put(currentColumnNames.get(i), textFields.get(i).getText());
                }
                return values;
            }
            return null;
        });

        return dialog;
    }

    private void insertRecord(Map<String, String> values) throws SQLException {
        StringBuilder columns = new StringBuilder();
        StringBuilder placeholders = new StringBuilder();
        List<String> valuesList = new ArrayList<>();

        for (int i = 1; i < currentColumnNames.size(); i++) { // Skip first column (ID)
            String columnName = currentColumnNames.get(i);
            if (i > 1) {
                columns.append(", ");
                placeholders.append(", ");
            }
            columns.append(columnName);
            placeholders.append("?");
            valuesList.add(values.get(columnName));
        }

        String sql = "INSERT INTO " + currentTable + " (" + columns + ") VALUES (" + placeholders + ")";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            for (int i = 0; i < valuesList.size(); i++) {
                pstmt.setString(i + 1, valuesList.get(i));
            }

            pstmt.executeUpdate();
        }
    }

    private void updateRecord(String primaryKeyValue, Map<String, String> values) throws SQLException {
        StringBuilder setClause = new StringBuilder();
        List<String> valuesList = new ArrayList<>();

        for (int i = 1; i < currentColumnNames.size(); i++) { // Skip first column (ID)
            String columnName = currentColumnNames.get(i);
            if (i > 1) {
                setClause.append(", ");
            }
            setClause.append(columnName).append(" = ?");
            valuesList.add(values.get(columnName));
        }

        String primaryKeyColumn = currentColumnNames.get(0);
        String sql = "UPDATE " + currentTable + " SET " + setClause + " WHERE " + primaryKeyColumn + " = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            for (int i = 0; i < valuesList.size(); i++) {
                pstmt.setString(i + 1, valuesList.get(i));
            }
            pstmt.setString(valuesList.size() + 1, primaryKeyValue);

            pstmt.executeUpdate();
        }
    }

    private void deleteRecord(String primaryKeyValue) throws SQLException {
        String primaryKeyColumn = currentColumnNames.get(0);
        String sql = "DELETE FROM " + currentTable + " WHERE " + primaryKeyColumn + " = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, primaryKeyValue);
            pstmt.executeUpdate();
        }
    }

    private void showError(String title, String header, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.showAndWait();
    }

    private void showInfo(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
