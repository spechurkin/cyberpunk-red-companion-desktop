package io.github.spechurkin.red_companion.controller;

import javafx.fxml.FXML;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class MainControllerTest {
    @Test
    void fxmlBindingsAndHandlersAreAnnotated() throws Exception {
        assertTrue(MainController.class.getDeclaredField("diceOverlay").isAnnotationPresent(FXML.class));

        String fxml;
        try (var input = getClass().getResourceAsStream("/io/github/spechurkin/red_companion/main-view.fxml")) {
            assertNotNull(input);
            fxml = new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }

        var idMatcher = Pattern.compile("fx:id=\"([^\"]+)\"").matcher(fxml);
        while (idMatcher.find()) {
            String id = idMatcher.group(1);
            Field field = Arrays.stream(MainController.class.getDeclaredFields())
                    .filter(candidate -> candidate.getName().equals(id))
                    .findFirst()
                    .orElse(null);
            if (field != null) {
                assertTrue(field.isAnnotationPresent(FXML.class), "Missing @FXML on field " + id);
            }
        }

        var actionMatcher = Pattern.compile("onAction=\"#([^\"]+)\"").matcher(fxml);
        while (actionMatcher.find()) {
            String action = actionMatcher.group(1);
            Method method = Arrays.stream(MainController.class.getDeclaredMethods())
                    .filter(candidate -> candidate.getName().equals(action))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("Missing onAction method " + action));
            assertTrue(method.isAnnotationPresent(FXML.class), "Missing @FXML on method " + action);
        }
    }

    @Test
    void nullableIntegerComparatorKeepsNullsLastInBothSortDirections() {
        List<Integer> values = new ArrayList<>(Arrays.asList(null, 5, 2, null, 9));

        var ascending = new ArrayList<>(values);
        ascending.sort(MainController.nullableIntegerComparator(() -> false));
        assertEquals(Arrays.asList(2, 5, 9, null, null), ascending);

        var descending = new ArrayList<>(values);
        descending.sort(MainController.nullableIntegerComparator(() -> true).reversed());
        assertEquals(Arrays.asList(9, 5, 2, null, null), descending);
    }

    @Test
    void safeIntegerStringConverterHandlesInvalidInputWithoutThrowing() {
        var converter = new MainController.SafeIntegerStringConverter();

        assertEquals(7, converter.fromString(" 7 "));
        assertEquals(0, converter.fromString("0"));
        assertNull(converter.fromString(""));
        assertNull(converter.fromString("   "));
        assertNull(converter.fromString("abc"));
        assertNull(converter.fromString("99999999999999"));
        assertNull(converter.fromString(null));
    }
}
