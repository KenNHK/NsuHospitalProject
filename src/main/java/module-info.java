// Java module setup declaring JavaFX dependencies and FXML access
module org.example.demo {

    requires javafx.controls;
    requires javafx.fxml;

    opens org.example.demo to javafx.fxml;
    exports org.example.demo to javafx.graphics;

}
