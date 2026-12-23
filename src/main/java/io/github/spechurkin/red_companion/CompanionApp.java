package io.github.spechurkin.red_companion;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.ResourceBundle;

public final class CompanionApp extends Application {
    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) throws IOException {
        var resources = ResourceBundle.getBundle("io.github.spechurkin.red_companion.messages");
        var loader = new FXMLLoader(
                CompanionApp.class.getResource("main-view.fxml"),
                resources
        );
        Parent root = loader.load();
        Scene scene = new Scene(root, 1420, 900);
        scene.getStylesheets().add(CompanionApp.class.getResource("theme.css").toExternalForm());

        stage.setTitle(resources.getString("app.title"));
        stage.setMinWidth(1120);
        stage.setMinHeight(720);
        stage.setScene(scene);
        stage.show();
    }
}
