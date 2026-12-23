package org.example.demo;

import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.StringConverter;
import storage.Checks;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/*
 * Reusable modal form dialog with an inline red error banner.
 * Builds a clean two-column GridPane (35% labels, 65% inputs) inside a
 * ScrollPane so tall forms stay usable on smaller screens.
 */
final class FormDialog {

    interface Action {
        void run() throws Exception;
    }


    private final Dialog<ButtonType> dialog = new Dialog<ButtonType>();
    private final GridPane grid = new GridPane();
    private final Label error = new Label();
    private final HBox controls = new HBox(8);
    private int row;


    // Dialog setup and owner attachment
    FormDialog(Window owner, String title) {
        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.setHeaderText(title);
        dialog.getDialogPane().getStylesheets().add(
                FormDialog.class.getResource("hospital.css").toExternalForm());
        dialog.getDialogPane().getStyleClass().add("form-dialog");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().setPrefWidth(500);

        // Two-column form layout (35% labels, 65% inputs)
        grid.setHgap(14);
        grid.setVgap(10);
        grid.setPadding(new Insets(6, 2, 6, 2));

        ColumnConstraints labels = new ColumnConstraints();
        labels.setPercentWidth(35);
        ColumnConstraints inputs = new ColumnConstraints();
        inputs.setPercentWidth(65);
        inputs.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labels, inputs);

        // Scrollable wrapper for tall forms
        error.getStyleClass().add("error-text");
        error.setWrapText(true);

        VBox content = new VBox(10, grid, controls, error);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(400);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        dialog.getDialogPane().setContent(scroll);
    }


    // Form field addition helpers

    private void add(String label, Control control, String id) {
        Label fieldLabel = new Label(label);
        fieldLabel.setWrapText(true);
        fieldLabel.setLabelFor(control);

        control.setId(id);
        control.setMaxWidth(Double.MAX_VALUE);

        grid.add(fieldLabel, 0, row);
        grid.add(control, 1, row++);
    }


    // Input field with inline side button (e.g. + Add type)
    void addRowWithButton(String label, Control control, String id, Button extraButton) {
        Label fieldLabel = new Label(label);
        fieldLabel.setWrapText(true);
        fieldLabel.setLabelFor(control);

        control.setId(id);
        control.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(control, Priority.ALWAYS);

        HBox box = new HBox(6, control, extraButton);
        grid.add(fieldLabel, 0, row);
        grid.add(box, 1, row++);
    }


    VBox options() {
        VBox choices = new VBox(5);
        grid.add(choices, 0, row++, 2, 1);

        return choices;
    }


    void notice(String message) {
        Label note = new Label(message);
        note.setWrapText(true);
        note.getStyleClass().add("muted");
        grid.add(note, 0, row++, 2, 1);
    }


    // Trailing row removal (used for prescription items)
    void removeLastRows(int count) {
        for (int i = 0; i < count; i++) {
            int last = grid.getChildren().size() - 1;
            grid.getChildren().remove(last);
            grid.getChildren().remove(last - 1);
            row--;
        }
    }


    void button(String caption, String id, Runnable handler) {
        Button button = new Button(caption);
        button.setId(id);
        button.setOnAction(event -> handler.run());
        controls.getChildren().add(button);
    }


    TextField text(String label, String id, String initial) {
        TextField field = new TextField(initial == null ? "" : initial);
        add(label, field, id);

        return field;
    }


    PasswordField password(String label, String id) {
        PasswordField field = new PasswordField();
        add(label, field, id);

        return field;
    }


    TextArea notes(String label, String id, String initial) {
        TextArea field = new TextArea(initial == null ? "" : initial);
        field.setPrefRowCount(3);
        field.setWrapText(true);
        add(label, field, id);

        return field;
    }


    <T> ComboBox<T> createCombo(List<T> values, String prompt, Function<T, String> display) {
        ComboBox<T> combo = new ComboBox<T>(FXCollections.observableArrayList(values));
        combo.setPromptText(prompt);

        // Custom display text converter for object combo boxes
        combo.setConverter(new StringConverter<T>() {
            @Override
            public String toString(T item) {
                return item == null ? "" : display.apply(item);
            }

            @Override
            public T fromString(String value) {
                return null;
            }
        });

        return combo;
    }


    <T> ComboBox<T> choice(String label, String id, List<T> values, Function<T, String> display) {
        ComboBox<T> combo = createCombo(values, "Select " + label.toLowerCase(), display);
        add(label, combo, id);

        return combo;
    }


    <T extends Enum<T>> ComboBox<T> choices(String label, String id, T[] values) {
        return choice(label, id, Arrays.asList(values), e -> e.name());
    }


    // Input reading and validation helpers

    static String required(TextInputControl field, String label) {
        return Checks.text(field.getText(), label);
    }


    static <T> T selected(ComboBox<T> field, String label) {
        T value = field.getValue();
        if (value == null) {
            throw new IllegalArgumentException("Select " + label);
        }

        return value;
    }


    static double amount(TextField field) {
        return Checks.parseMoney(field.getText());
    }


    static int number(TextField field, int min, int max) {
        int value;
        try {
            value = Integer.parseInt(required(field, "Number"));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid whole number");
        }

        if (value < min || value > max) {
            throw new IllegalArgumentException("Enter a number between " + min + " and " + max);
        }

        return value;
    }


    static LocalDateTime time(TextField field) {
        return parseTime(required(field, "Appointment time"));
    }


    static LocalDateTime parseTime(String value) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm")
                .withResolverStyle(ResolverStyle.STRICT);

        return LocalDateTime.parse(value, formatter);
    }


    static char[] confirmed(PasswordField value, PasswordField repeat) {
        String password = value.getText();
        if (password.length() < 8 || !password.equals(repeat.getText())) {
            throw new IllegalArgumentException("Passwords must match and contain at least 8 characters");
        }

        return password.toCharArray();
    }


    /*
     * Dialog submission and validation guard.
     * addEventFilter runs BEFORE JavaFX closes the dialog window.
     * When a validation or business rule error happens, event.consume()
     * stops the dialog from closing so the user sees the error message
     * without losing what they already typed.
     */
    void show(Action action) throws IOException {
        show("Save", action);
    }


    void show(String caption, Action action) throws IOException {
        Button submit = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        submit.setId("form-submit");
        submit.setText(caption);
        submit.getStyleClass().add("primary-button");

        IOException[] storageError = new IOException[1];

        submit.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                action.run();
            } catch (IOException e) {
                storageError[0] = e;
            } catch (Exception e) {
                // Validation error display (dialog stays open)
                event.consume();
                if (e instanceof NumberFormatException) {
                    error.setText("Enter a valid whole number.");
                } else if (e instanceof DateTimeException) {
                    error.setText("Use a real date (yyyy-MM-dd) and, for visits, a time (HH:mm).");
                } else if (e.getMessage() == null) {
                    error.setText("Check the entered information");
                } else {
                    error.setText(e.getMessage());
                }
            }
        });

        dialog.showAndWait();
        if (storageError[0] != null) {
            throw storageError[0];
        }
    }
}
