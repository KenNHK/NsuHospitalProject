package com.example.hospitalmanagementsystem;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.io.IOException;



public class Launcher extends Application {
    @Override
    public void start(Stage stage) throws IOException {


        Label title = new Label("Welcome to NSU Hospital");
        title.setStyle("-fx-font-size: 25; -fx-text-fill: purple");
        VBox root = new VBox(10, title);

        stage.setTitle("NSU Hospital");
        stage.setScene(new Scene(root, 360, 400));
        stage.show();


    }


    public static void main(String[] args) {

        Application.launch(Launcher.class, args);

    }


}








