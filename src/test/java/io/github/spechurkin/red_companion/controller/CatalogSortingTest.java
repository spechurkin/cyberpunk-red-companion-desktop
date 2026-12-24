package io.github.spechurkin.red_companion.controller;

import io.github.spechurkin.red_companion.model.CatalogItem;
import org.junit.jupiter.api.Test;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CatalogSortingTest {
    private static final Collator RUSSIAN = Collator.getInstance(Locale.forLanguageTag("ru"));

    private static CatalogItem item(String id, String name, String source, int page, int price, String damage) {
        return new CatalogItem(id, name, "Снаряжение", source, page, price, "", damage, "", 0, 0, 0, "");
    }

    @Test
    void sortsSourcesByNameAndNumericPage() {
        var items = List.of(
                item("1", "A", "Чёрный хром", 12, 100, ""),
                item("2", "B", "Core", 100, 100, ""),
                item("3", "C", "Interface 2.5", 114, 100, ""),
                item("4", "D", "Core", 93, 100, ""),
                item("5", "E", "Interface 2.5", 13, 100, "")
        );

        var sortedIds = items.stream()
                .sorted(MainController.catalogSourceComparator(RUSSIAN))
                .map(CatalogItem::id)
                .toList();

        assertEquals(List.of("4", "2", "5", "3", "1"), sortedIds);
    }

    @Test
    void keepsZeroPriceItemsLastInBothDirections() {
        var items = List.of(
                item("zero", "Правило", "Interface 2.5", 4, 0, ""),
                item("expensive", "Имплант", "Core", 112, 10_000, ""),
                item("cheap", "Патроны", "Core", 93, 50, ""),
                item("mid", "Пистолет", "Core", 93, 100, "")
        );
        var byPriceAsc = Comparator.comparingInt(CatalogItem::price);

        var ascIds = items.stream()
                .sorted(MainController.catalogSortComparator(byPriceAsc, true, false))
                .map(CatalogItem::id)
                .toList();
        var descIds = items.stream()
                .sorted(MainController.catalogSortComparator(byPriceAsc.reversed(), true, false))
                .map(CatalogItem::id)
                .toList();

        assertEquals(List.of("cheap", "mid", "expensive", "zero"), ascIds);
        assertEquals(List.of("expensive", "mid", "cheap", "zero"), descIds);
    }

    @Test
    void keepsEmptyStatsItemsLastInBothDirections() {
        var items = List.of(
                item("empty", "Фонарик", "Core", 100, 20, ""),
                item("high", "Винтовка", "Core", 93, 500, "5d6"),
                item("low", "Нож", "Core", 95, 50, "1d6")
        );
        var byDamage = Comparator.comparing(CatalogItem::damage, RUSSIAN);

        var ascIds = items.stream()
                .sorted(MainController.catalogSortComparator(byDamage, false, true))
                .map(CatalogItem::id)
                .toList();
        var descIds = items.stream()
                .sorted(MainController.catalogSortComparator(byDamage.reversed(), false, true))
                .map(CatalogItem::id)
                .toList();

        assertEquals(List.of("low", "high", "empty"), ascIds);
        assertEquals(List.of("high", "low", "empty"), descIds);
    }

    @Test
    void returnsNullWhenTableSortIsCleared() {
        assertNull(MainController.catalogSortComparator(null, true, false));
    }

    @Test
    void usesAsciiDashForUnpricedCatalogItems() {
        assertEquals("-", item("free", "Правило", "Core", 1, 0, "").priceLabel());
    }
}
