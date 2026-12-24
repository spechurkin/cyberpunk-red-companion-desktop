package io.github.spechurkin.red_companion.view;

import io.github.spechurkin.red_companion.view.ThemeService.ThemeMode;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeServiceTest {
    private static final String RESOURCES_ROOT = "/io/github/spechurkin/red_companion/";
    private static final String THEMES_ROOT = RESOURCES_ROOT + "themes/";
    private static final Pattern ICON_URL_PATTERN = Pattern.compile("url\\(\"(icons/[^\"]+\\.png)\"\\)");
    private static final Pattern TOKEN_PATTERN = Pattern.compile("(-cpr-[a-z-]+)\\s*:\\s*(#[0-9a-fA-F]{6})");
    private static final Pattern RULE_PATTERN = Pattern.compile("(?s)([^{}]+)\\{([^{}]*)\\}");
    private static final Pattern HEX_PATTERN = Pattern.compile("#[0-9a-fA-F]{6}");

    @Test
    void classifiesLightAndDarkThemes() {
        assertFalse(ThemeMode.LIGHT.isDark());
        assertFalse(ThemeMode.DANGER_GAL_LIGHT.isDark());
        assertTrue(ThemeMode.DARK.isDark());
        assertTrue(ThemeMode.BLACKOUT.isDark());
        assertTrue(ThemeMode.DANGER_GAL_DARK.isDark());
    }

    @Test
    void providesRichTextStylesheetForEveryTheme() {
        for (ThemeMode mode : ThemeMode.values()) {
            assertNotNull(ThemeService.richTextStylesheet(mode), "Missing rich text CSS for " + mode);
        }
    }

    @Test
    void resolvesEveryDarkEditorIconAndHiDpiVariant() throws IOException {
        String css = readBaseCss();
        Matcher matcher = ICON_URL_PATTERN.matcher(css);
        List<String> icons = matcher.results().map(result -> result.group(1)).toList();

        assertFalse(icons.isEmpty(), "Expected dark editor icon URLs in base.css");
        for (String relativePath : icons) {
            assertNotNull(
                    ThemeServiceTest.class.getResource(THEMES_ROOT + relativePath),
                    "Missing icon: " + relativePath
            );
            String hiDpiPath = relativePath.replace(".png", "@2x.png");
            assertNotNull(
                    ThemeServiceTest.class.getResource(THEMES_ROOT + hiDpiPath),
                    "Missing @2x icon: " + hiDpiPath
            );
        }
    }

    @Test
    void scopesEditorComboCellRuleToClosedButton() throws IOException {
        String css = readBaseCss();

        assertFalse(
                css.contains(".rich-text-editor .combo-box-base .list-cell"),
                "Descendant selector leaks closed-button styling into dropdown popup cells"
        );
        assertTrue(css.contains(".rich-text-editor .combo-box-base > .list-cell"));
    }

    @Test
    void boldsOnlyBasicSkillsInSkillTable() throws IOException {
        String css = readBaseCss();

        assertTrue(css.contains(".skill-basic-row .skill-name-label"));
        assertFalse(css.contains(".skill-parent-row .skill-name-label"));
    }

    @Test
    void usesVisibleTableHeaderRuleForSkillGroupHeader() throws IOException {
        String css = readBaseCss();
        String border = ruleProperty(css, ".skill-group-header", "-fx-border-color");
        assertNotNull(border);
        assertTrue(border.contains("-cpr-table-hdr-rule"), "Expected -cpr-table-hdr-rule on .skill-group-header");
    }

    @Test
    void updatesActiveModeWithoutSceneInApplyInitial() {
        ThemeMode previous = ThemeService.activeMode();
        try {
            ThemeService.applyInitial(null, ThemeMode.DANGER_GAL_LIGHT);
            assertEquals(ThemeMode.DANGER_GAL_LIGHT, ThemeService.activeMode());
            ThemeService.applyInitial(null, null);
            assertEquals(ThemeMode.BLACKOUT, ThemeService.activeMode());
        } finally {
            ThemeService.applyInitial(null, previous);
        }
    }

    @Test
    void meetsWcagAaContrastAcrossAllThemes() throws IOException {
        List<String> failures = new ArrayList<>();
        List<String> surfaces = List.of(
                "-cpr-bg", "-cpr-bg-bar", "-cpr-rail", "-cpr-surface",
                "-cpr-surface-elev", "-cpr-surface-input",
                "-cpr-row-even", "-cpr-row-odd", "-cpr-row-hover", "-cpr-row-selected",
                "-cpr-control-bg", "-cpr-control-hover"
        );
        List<String> promptSurfaces = List.of("-cpr-surface-input", "-cpr-control-bg", "-cpr-surface");
        List<String> accentTextSurfaces = new ArrayList<>(surfaces);
        accentTextSurfaces.add("-cpr-accent-soft");
        List<String> semanticSurfaces = List.of(
                "-cpr-bg", "-cpr-bg-bar", "-cpr-surface", "-cpr-surface-elev",
                "-cpr-row-even", "-cpr-row-odd", "-cpr-row-hover", "-cpr-row-selected"
        );
        List<String> dangerBorderSurfaces = List.of(
                "-cpr-bg", "-cpr-rail", "-cpr-surface", "-cpr-row-even",
                "-cpr-row-odd", "-cpr-row-hover", "-cpr-row-selected", "-cpr-danger-hover-bg"
        );

        for (ThemeMode mode : ThemeMode.values()) {
            String slug = mode.slug();
            String themeCss = readResource(THEMES_ROOT + slug + "/theme.css");
            Map<String, String> t = parseTokens(themeCss);

            for (String fg : List.of("-cpr-text", "-cpr-text-secondary", "-cpr-text-muted")) {
                for (String bg : surfaces) {
                    assertContrast(failures, slug, fg + " on " + bg, t.get(fg), t.get(bg), 4.5);
                }
            }
            for (String bg : promptSurfaces) {
                assertContrast(failures, slug, "-cpr-text-prompt on " + bg, t.get("-cpr-text-prompt"), t.get(bg), 4.5);
            }
            for (String bg : accentTextSurfaces) {
                assertContrast(failures, slug, "-cpr-accent-text on " + bg, t.get("-cpr-accent-text"), t.get(bg), 4.5);
            }
            for (String fg : List.of("-cpr-good", "-cpr-warning", "-cpr-danger")) {
                for (String bg : semanticSurfaces) {
                    assertContrast(failures, slug, fg + " on " + bg, t.get(fg), t.get(bg), 4.5);
                }
            }
            assertContrast(failures, slug, "-cpr-danger on -cpr-danger-hover-bg", t.get("-cpr-danger"), t.get("-cpr-danger-hover-bg"), 4.5);
            for (String bg : List.of("-cpr-accent-btn", "-cpr-accent-hover", "-cpr-accent-pressed")) {
                assertContrast(failures, slug, "-cpr-on-accent on " + bg, t.get("-cpr-on-accent"), t.get(bg), 4.5);
            }
            for (String bg : accentTextSurfaces) {
                assertContrast(failures, slug, "-cpr-accent on " + bg, t.get("-cpr-accent"), t.get(bg), 3.0);
                assertContrast(failures, slug, "-cpr-border-control on " + bg, t.get("-cpr-border-control"), t.get(bg), 3.0);
                assertContrast(failures, slug, "-cpr-accent-btn on " + bg, t.get("-cpr-accent-btn"), t.get(bg), 3.0);
            }
            assertContrast(failures, slug, "-cpr-accent on -cpr-track", t.get("-cpr-accent"), t.get("-cpr-track"), 3.0);
            assertContrast(failures, slug, "-cpr-accent on -cpr-danger-hover-bg", t.get("-cpr-accent"), t.get("-cpr-danger-hover-bg"), 3.0);
            for (String bg : dangerBorderSurfaces) {
                assertContrast(failures, slug, "-cpr-danger-border on " + bg, t.get("-cpr-danger-border"), t.get(bg), 3.0);
            }

            String hdrBg = t.get("-cpr-table-hdr-bg");
            int[] hdrHover = blendWhite(parseHex(hdrBg), 0.08);
            assertContrast(failures, slug, "-cpr-table-hdr-fg on -cpr-table-hdr-bg", t.get("-cpr-table-hdr-fg"), hdrBg, 4.5);
            assertContrast(failures, slug, "-cpr-table-hdr-rule on -cpr-table-hdr-bg", t.get("-cpr-table-hdr-rule"), hdrBg, 3.0);
            assertContrast(failures, slug, "-cpr-table-hdr-fg on hdr:hover", parseHex(t.get("-cpr-table-hdr-fg")), hdrHover, 4.5);
            assertContrast(failures, slug, "-cpr-table-hdr-rule on hdr:hover", parseHex(t.get("-cpr-table-hdr-rule")), hdrHover, 3.0);

            String badgeBg = ruleProperty(themeCss, ".die-result-badge", "-fx-background-color");
            String badgeFg = ruleProperty(themeCss, ".die-result-badge", "-fx-text-fill");
            String badgeBd = ruleProperty(themeCss, ".die-result-badge", "-fx-border-color");
            assertContrast(failures, slug, "die-result-badge text", badgeFg, badgeBg, 4.5);
            assertContrast(failures, slug, "die-result-badge border vs bg", badgeBd, badgeBg, 3.0);
            assertContrast(failures, slug, "die-result-badge border vs surface", badgeBd, t.get("-cpr-surface"), 3.0);

            String rteCss = readResource(THEMES_ROOT + slug + "/rich-text-editor.css");
            String bodyBg = matchGroup(rteCss, "background:\\s*(#[0-9a-fA-F]{6})");
            String bodyFg = matchGroup(rteCss, "color:\\s*(#[0-9a-fA-F]{6})");
            String linkFg = matchGroup(rteCss, "a\\s*\\{\\s*color:\\s*(#[0-9a-fA-F]{6})");
            String bqBorder = matchGroup(rteCss, "blockquote\\s*\\{[^}]*border-left:\\s*3px solid\\s*(#[0-9a-fA-F]{6})");
            String bqText = matchGroup(rteCss, "blockquote\\s*\\{[^}]*color:\\s*(#[0-9a-fA-F]{6})");
            String codeBg = matchGroup(rteCss, "code,\\s*pre\\s*\\{[^}]*background:\\s*(#[0-9a-fA-F]{6})");
            String codeFg = matchGroup(rteCss, "code,\\s*pre\\s*\\{[^}]*color:\\s*(#[0-9a-fA-F]{6})");
            String selBg = matchGroup(rteCss, "::selection\\s*\\{[^}]*background:\\s*(#[0-9a-fA-F]{6})");
            String selFg = matchGroup(rteCss, "::selection\\s*\\{[^}]*color:\\s*(#[0-9a-fA-F]{6})");
            assertContrast(failures, slug, "rte body", bodyFg, bodyBg, 4.5);
            assertContrast(failures, slug, "rte a", linkFg, bodyBg, 4.5);
            assertContrast(failures, slug, "rte blockquote border", bqBorder, bodyBg, 3.0);
            assertContrast(failures, slug, "rte blockquote text", bqText, bodyBg, 4.5);
            assertContrast(failures, slug, "rte code/pre", codeFg, codeBg, 4.5);
            assertContrast(failures, slug, "rte ::selection", selFg, selBg, 4.5);
        }

        assertTrue(failures.isEmpty(), "WCAG contrast failures:\n" + String.join("\n", failures));
    }

    @Test
    void keepsMessageBundlesInParityWithEnglishFallback() throws IOException {
        Properties en = readProperties(RESOURCES_ROOT + "messages.properties");
        Properties ru = readProperties(RESOURCES_ROOT + "messages_ru.properties");
        assertEquals(Set.copyOf(en.stringPropertyNames()), Set.copyOf(ru.stringPropertyNames()));
        for (String key : en.stringPropertyNames()) {
            String value = en.getProperty(key);
            boolean hasCyrillic = value.codePoints().anyMatch(cp -> cp >= 0x0400 && cp <= 0x04FF);
            assertFalse(hasCyrillic, "Unexpected Cyrillic text in English fallback key " + key + ": " + value);
        }
    }

    private static String readBaseCss() throws IOException {
        return readResource(THEMES_ROOT + "base.css");
    }

    private static String readResource(String path) throws IOException {
        try (InputStream stream = ThemeServiceTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, "Missing resource: " + path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Properties readProperties(String path) throws IOException {
        Properties properties = new Properties();
        try (InputStream stream = ThemeServiceTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, "Missing properties: " + path);
            properties.load(new java.io.InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        return properties;
    }

    private static Map<String, String> parseTokens(String css) {
        Map<String, String> tokens = new HashMap<>();
        Matcher matcher = TOKEN_PATTERN.matcher(css);
        while (matcher.find()) {
            tokens.put(matcher.group(1), matcher.group(2));
        }
        return tokens;
    }

    private static String ruleProperty(String css, String selector, String property) {
        Matcher matcher = RULE_PATTERN.matcher(css);
        while (matcher.find()) {
            if (matcher.group(1).trim().equals(selector)) {
                Matcher propMatcher = Pattern.compile(Pattern.quote(property) + "\\s*:\\s*([^;]+);").matcher(matcher.group(2));
                return propMatcher.find() ? propMatcher.group(1).trim() : null;
            }
        }
        return null;
    }

    private static String matchGroup(String text, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        assertTrue(matcher.find(), "Pattern not found: " + regex);
        return matcher.group(1);
    }

    private static void assertContrast(List<String> failures, String theme, String label, String fg, String bg, double min) {
        assertTrue(HEX_PATTERN.matcher(fg).matches(), "Invalid fg hex for " + theme + " " + label + ": " + fg);
        assertTrue(HEX_PATTERN.matcher(bg).matches(), "Invalid bg hex for " + theme + " " + label + ": " + bg);
        assertContrast(failures, theme, label, parseHex(fg), parseHex(bg), min);
    }

    private static void assertContrast(List<String> failures, String theme, String label, int[] fg, int[] bg, double min) {
        double ratio = contrastRatio(fg, bg);
        if (ratio < min) {
            failures.add(String.format("%s | %s = %.2f (< %.1f)", theme, label, ratio, min));
        }
    }

    private static int[] parseHex(String hex) {
        String value = hex.substring(1);
        return new int[]{
                Integer.parseInt(value.substring(0, 2), 16),
                Integer.parseInt(value.substring(2, 4), 16),
                Integer.parseInt(value.substring(4, 6), 16)
        };
    }

    private static int[] blendWhite(int[] bg, double alpha) {
        return new int[]{
                (int) Math.round(255 * alpha + bg[0] * (1 - alpha)),
                (int) Math.round(255 * alpha + bg[1] * (1 - alpha)),
                (int) Math.round(255 * alpha + bg[2] * (1 - alpha))
        };
    }

    private static double contrastRatio(int[] a, int[] b) {
        double lumA = luminance(a);
        double lumB = luminance(b);
        double lighter = Math.max(lumA, lumB);
        double darker = Math.min(lumA, lumB);
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double luminance(int[] rgb) {
        return 0.2126 * linearize(rgb[0]) + 0.7152 * linearize(rgb[1]) + 0.0722 * linearize(rgb[2]);
    }

    private static double linearize(int channel) {
        double c = channel / 255.0;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }
}
