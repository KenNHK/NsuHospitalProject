package org.example.demo;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.nio.file.Path;

public class HelloApplication extends Application {

    private HelloController controller;

    public HelloApplication() {}

    // JavaFX entry point and 1260x720 main window setup
    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("hello-view.fxml"));
        Scene scene = new Scene(loader.load(), 1260, 720);
        scene.getStylesheets().add(getClass().getResource("hospital.css").toExternalForm());

        controller = loader.getController();

        stage.setTitle("Hospital Management System");
        stage.setMinWidth(960);
        stage.setMinHeight(620);
        stage.setScene(scene);

        // Local hospital data folder initialization
        controller.open(Path.of("data"));
        stage.show();
    }


    // Window close cleanup and file lock release
    @Override
    public void stop() throws Exception {
        if (controller != null) {
            controller.close();
        }
    }


    public static void main(String[] args) {
        launch(args);
    }
}
