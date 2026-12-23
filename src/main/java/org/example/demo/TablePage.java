package org.example.demo;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

/*
 * Reusable searchable table page with a live filter bar and action buttons.
 * Wraps the table rows inside a JavaFX FilteredList (backed by an
 * ObservableList) so typing in the search box or changing an extra dropdown
 * (like blood group) hides non-matching rows instantly without reloading.
 */
final class TablePage<T> {

    final VBox view = new VBox(10);
    final TableView<T> table = new TableView<T>();
    final FlowPane actions = new FlowPane(8, 8);

    private final TextField search = new TextField();
    private final Label total = new Label();
    private final HBox tools = new HBox(8);
    private final ArrayList<Function<T, String>> fields = new ArrayList<Function<T, String>>();
    private final FilteredList<T> filtered;
    private Predicate<T> extraFilter;


    TablePage(String id, List<T> items, String searchPrompt) {
        view.getStyleClass().add("surface");

        // Live filtered list wrapper
        filtered = new FilteredList<T>(FXCollections.observableArrayList(items));
        table.setId(id + "-table");
        table.setItems(filtered);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No records to display"));
        table.setPrefHeight(300);
        table.setMinHeight(190);
        VBox.setVgrow(table, Priority.ALWAYS);

        // Search box and record count bar
        search.setId(id + "-search");
        search.setPromptText(searchPrompt);
        search.setPrefWidth(235);
        total.setText(countLabel(items.size()));
        total.getStyleClass().add("muted");
        search.textProperty().addListener((obs, oldVal, newVal) -> applyFilter());

        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);

        tools.getChildren().addAll(search, gap, total);
        tools.setAlignment(Pos.CENTER_LEFT);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.setManaged(false);
        actions.setVisible(false);

        view.getChildren().addAll(tools, table, actions);
    }


    // Filtering helpers

    void addFilterControl(Node control) {
        int insertIndex = Math.max(1, tools.getChildren().size() - 2);
        tools.getChildren().add(insertIndex, control);
    }


    void setExtraFilter(Predicate<T> filter) {
        this.extraFilter = filter;
        applyFilter();
    }


    void applyFilter() {
        String text = search.getText();
        String query = text == null ? "" : text.strip().toLowerCase(Locale.ROOT);

        filtered.setPredicate(item -> {
            if (extraFilter != null && !extraFilter.test(item)) {
                return false;
            }

            if (query.isEmpty()) {
                return true;
            }

            for (int i = 0; i < fields.size(); i++) {
                String value = fields.get(i).apply(item);
                if (value != null && value.toLowerCase(Locale.ROOT).contains(query)) {
                    return true;
                }
            }

            return false;
        });

        total.setText(countLabel(filtered.size()));
    }


    private String countLabel(int count) {
        return count == 1 ? "1 record" : count + " records";
    }


    String getSearchText() {
        return search.getText() == null ? "" : search.getText();
    }


    void setSearchText(String text) {
        search.setText(text == null ? "" : text);
    }


    // Column, selection, and button helpers

    TablePage<T> column(String name, Function<T, String> field) {
        fields.add(field);
        TableColumn<T, String> column = new TableColumn<T, String>(name);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(field.apply(data.getValue())));
        column.setMinWidth(80);
        table.getColumns().add(column);

        return this;
    }


    T selected() {
        T item = table.getSelectionModel().getSelectedItem();
        if (item == null) {
            throw new IllegalStateException("Select a row first");
        }

        return item;
    }


    void add(Button... buttons) {
        if (buttons.length > 0) {
            actions.setManaged(true);
            actions.setVisible(true);
            actions.getChildren().addAll(buttons);
        }
    }
}
