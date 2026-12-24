package io.github.spechurkin.red_companion.view;

import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.net.URL;
import java.util.List;
import java.util.Objects;
import java.util.prefs.Preferences;

public final class ThemeService {
    private static final String BASE = "/io/github/spechurkin/red_companion/";
    private static final String THEMES = BASE + "themes/";
    private static final String BASE_CSS = THEMES + "base.css";
    private static final String PREF_KEY = "ui.theme";
    private static final String DARK_STYLE_CLASS = "theme-dark";

    private static final List<String> FONT_FILES = List.of(
            "fonts/Oswald-Medium.ttf",
            "fonts/Oswald-SemiBold.ttf",
            "fonts/Oswald-Bold.ttf",
            "fonts/IBMPlexSans-Regular.ttf",
            "fonts/IBMPlexSans-Medium.ttf",
            "fonts/IBMPlexSans-SemiBold.ttf",
            "fonts/IBMPlexSans-Bold.ttf",
            "fonts/IBMPlexMono-Regular.ttf",
            "fonts/IBMPlexMono-SemiBold.ttf",
            "fonts/IBMPlexMono-Bold.ttf"
    );

    private static final List<String> ICON_FILES = List.of(
            "assets/app-icon-32.png",
            "assets/app-icon-64.png",
            "assets/app-icon-256.png"
    );

    private static boolean fontsLoaded;
    private static ThemeMode activeMode = ThemeMode.BLACKOUT;

    private ThemeService() {
    }

    public enum ThemeMode {
        LIGHT("light", "Светлая", false, "#cc3c28", "#ffffff", "#1e1e22", "#cc3c28"),
        DARK("dark", "Тёмная", true, "#2c2c2c", "#64fcdc", "#171717", "#64fcdc"),
        BLACKOUT("blackout", "Blackout", true, "#cc3c28", "#f5f5f5", "#141010", "#e04732"),
        DANGER_GAL_LIGHT("danger-gal-light", "Danger Gal Light", false, "#383450", "#ffffff", "#5a5e8f", "#383450"),
        DANGER_GAL_DARK("danger-gal-dark", "Danger Gal Dark", true, "#2c2c2c", "#dc80b4", "#171416", "#ee9cc9");

        private final String slug;
        private final String label;
        private final boolean dark;
        private final String d6Fill;
        private final String d6Edge;
        private final String d10Fill;
        private final String d10Edge;

        ThemeMode(String slug, String label, boolean dark, String d6Fill, String d6Edge, String d10Fill, String d10Edge) {
            this.slug = slug;
            this.label = label;
            this.dark = dark;
            this.d6Fill = d6Fill;
            this.d6Edge = d6Edge;
            this.d10Fill = d10Fill;
            this.d10Edge = d10Edge;
        }

        public String slug() {
            return slug;
        }

        public String label() {
            return label;
        }

        public boolean isDark() {
            return dark;
        }

        public String d6Fill() {
            return d6Fill;
        }

        public String d6Edge() {
            return d6Edge;
        }

        public String d10Fill() {
            return d10Fill;
        }

        public String d10Edge() {
            return d10Edge;
        }

        @Override
        public String toString() {
            return label;
        }

        public static ThemeMode fromSlug(String value) {
            for (ThemeMode mode : values()) {
                if (mode.slug.equalsIgnoreCase(value)) {
                    return mode;
                }
            }
            return BLACKOUT;
        }
    }

    public static void loadFonts() {
        if (fontsLoaded) {
            return;
        }
        // Load static TTFs once so Prism resolves Oswald and IBM Plex identically across OSes.
        for (String path : FONT_FILES) {
            try (var stream = ThemeService.class.getResourceAsStream(BASE + path)) {
                if (stream != null) {
                    Font.loadFont(stream, 13);
                }
            } catch (Exception ignored) {
                // Fall back to system sans/mono if a bundled font cannot be read.
            }
        }
        fontsLoaded = true;
    }

    public static void applyIcons(Stage stage) {
        if (stage == null) {
            return;
        }
        for (String path : ICON_FILES) {
            Image image = loadImage(path);
            if (image != null) {
                stage.getIcons().add(image);
            }
        }
    }

    public static ThemeMode loadSavedMode() {
        try {
            var prefs = Preferences.userNodeForPackage(ThemeService.class);
            return ThemeMode.fromSlug(prefs.get(PREF_KEY, ThemeMode.BLACKOUT.slug()));
        } catch (RuntimeException ignored) {
            return ThemeMode.BLACKOUT;
        }
    }

    public static ThemeMode activeMode() {
        return activeMode;
    }

    public static void apply(Scene scene, ThemeMode mode) {
        apply(scene, mode, true);
    }

    public static void applyInitial(Scene scene, ThemeMode mode) {
        apply(scene, mode, false);
    }

    private static void apply(Scene scene, ThemeMode mode, boolean persist) {
        activeMode = mode == null ? ThemeMode.BLACKOUT : mode;
        if (persist) {
            persistMode(activeMode);
        }
        if (scene == null) {
            return;
        }
        var sheets = scene.getStylesheets();
        String baseUrl = resourceUrl(BASE_CSS);
        sheets.removeIf(url -> url.contains(THEMES) && !url.equals(baseUrl));
        if (!sheets.contains(baseUrl)) {
            sheets.add(0, baseUrl);
        }
        sheets.add(resourceUrl(THEMES + activeMode.slug() + "/theme.css"));
        if (scene.getRoot() == null) {
            return;
        }
        var rootClasses = scene.getRoot().getStyleClass();
        if (activeMode.isDark()) {
            if (!rootClasses.contains(DARK_STYLE_CLASS)) {
                rootClasses.add(DARK_STYLE_CLASS);
            }
        } else {
            rootClasses.remove(DARK_STYLE_CLASS);
        }
    }

    public static URL richTextStylesheet(ThemeMode mode) {
        ThemeMode target = mode == null ? activeMode : mode;
        return ThemeService.class.getResource(THEMES + target.slug() + "/rich-text-editor.css");
    }

    public static Image wordmark(ThemeMode mode) {
        ThemeMode target = mode == null ? activeMode : mode;
        return loadImage("themes/" + target.slug() + "/wordmark.png");
    }

    public static Image ecgStrip(ThemeMode mode) {
        ThemeMode target = mode == null ? activeMode : mode;
        return loadImage("themes/" + target.slug() + "/ecg.png");
    }

    private static void persistMode(ThemeMode mode) {
        try {
            Preferences.userNodeForPackage(ThemeService.class).put(PREF_KEY, mode.slug());
        } catch (RuntimeException ignored) {
            // Ignore read-only preference stores in restricted environments.
        }
    }

    private static Image loadImage(String relativePath) {
        var stream = ThemeService.class.getResourceAsStream(BASE + relativePath);
        return stream == null ? null : new Image(stream);
    }

    private static String resourceUrl(String path) {
        return Objects.requireNonNull(ThemeService.class.getResource(path), "Missing resource: " + path)
                .toExternalForm();
    }
}
