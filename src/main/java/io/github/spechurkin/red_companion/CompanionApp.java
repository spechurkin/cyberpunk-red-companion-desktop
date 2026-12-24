package io.github.spechurkin.red_companion;

import io.github.spechurkin.red_companion.view.ThemeService;
import io.github.spechurkin.red_companion.view.ThemeService.ThemeMode;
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
        ThemeService.loadFonts();
        // Set activeMode before FXMLLoader runs MainController.initialize().
        ThemeMode initialMode = ThemeService.loadSavedMode();
        ThemeService.applyInitial(null, initialMode);
        var resources = ResourceBundle.getBundle("io.github.spechurkin.red_companion.messages");
        var loader = new FXMLLoader(
                CompanionApp.class.getResource("main-view.fxml"),
                resources
        );
        Parent root = loader.load();
        Scene scene = new Scene(root, 1280, 720);
        ThemeService.applyInitial(scene, initialMode);
        ThemeService.applyIcons(stage);

        stage.setTitle(resources.getString("app.title"));
        stage.setMinWidth(1120);
        stage.setMinHeight(720);
        stage.setScene(scene);
        stage.show();
    }
}
