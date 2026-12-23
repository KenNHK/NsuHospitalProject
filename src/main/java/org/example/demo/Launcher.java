package org.example.demo;

import javafx.application.Application;


// Plain main() entry point that launches the JavaFX HelloApplication window
public class Launcher {

    private Launcher() {}


    public static void main(String[] args) {
        Application.launch(HelloApplication.class, args);
    }
}
