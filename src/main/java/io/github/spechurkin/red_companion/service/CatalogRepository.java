package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.CatalogItem;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class CatalogRepository {
    private static final String RESOURCE = "/io/github/spechurkin/red_companion/data/catalog.tsv";

    private CatalogRepository() {
    }

    public static List<CatalogItem> load() {
        var stream = CatalogRepository.class.getResourceAsStream(RESOURCE);
        if (stream == null) {
            throw new IllegalStateException("Не найден справочник " + RESOURCE);
        }

        var items = new ArrayList<CatalogItem>();
        try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] columns = line.split("\t", -1);
                if (columns.length != 13) {
                    throw new IllegalStateException(
                            "Строка " + lineNumber + " справочника содержит " + columns.length + " полей вместо 13"
                    );
                }
                items.add(new CatalogItem(
                        columns[0], columns[1], columns[2], columns[3],
                        number(columns[4]), number(columns[5]),
                        columns[6], columns[7], columns[8],
                        number(columns[9]), number(columns[10]), number(columns[11]), columns[12]
                ));
            }
        } catch (IOException error) {
            throw new IllegalStateException("Не удалось прочитать встроенный справочник", error);
        }
        return List.copyOf(items);
    }

    private static int number(String value) {
        return value.isBlank() ? 0 : Integer.parseInt(value);
    }
}
