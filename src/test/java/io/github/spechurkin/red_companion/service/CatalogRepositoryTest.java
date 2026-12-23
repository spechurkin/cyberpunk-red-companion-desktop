package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.CatalogItem;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CatalogRepositoryTest {
    private static String categoryOf(java.util.List<CatalogItem> catalog, String id) {
        return catalog.stream()
                .filter(item -> item.id().equals(id))
                .findFirst()
                .orElseThrow()
                .category();
    }

    @Test
    void loadsCatalogFromAllThreeRussianSources() {
        var catalog = CatalogRepository.load();

        assertEquals(454, catalog.size());
        assertTrue(catalog.stream().anyMatch(item -> item.source().equals("Core")));
        assertTrue(catalog.stream().anyMatch(item -> item.source().equals("Interface 2.5")));
        assertTrue(catalog.stream().anyMatch(item -> item.source().equals("Чёрный хром")));
        assertTrue(catalog.stream().allMatch(item -> !item.id().isBlank() && !item.name().isBlank()));
    }

    @Test
    void assignsCyberwareToSpecificCategories() {
        var catalog = CatalogRepository.load();

        assertEquals("Нейроимплант", categoryOf(catalog, "core-neural-link"));
        assertEquals("Киберрука", categoryOf(catalog, "core-popup-gun"));
        assertEquals("Кибернога", categoryOf(catalog, "core-jump-booster"));
        assertEquals("Система кибераудио", categoryOf(catalog, "core-radio-communicator"));
        assertEquals("Боргимплант", categoryOf(catalog, "interface-bug-eye"));
        assertEquals("Стилевые импланты", categoryOf(catalog, "core-emp-threading"));
        assertEquals("Нейроимплант", categoryOf(catalog, "core-skill-chip"));
        assertEquals("Система кибераудио", categoryOf(catalog, "core-amplified-hearing"));
        assertEquals("Киберглаз", categoryOf(catalog, "core-teleoptics"));
        assertEquals("Внутренние киберимпланты", categoryOf(catalog, "core-cybersnake"));
        assertEquals("Внешние киберимпланты", categoryOf(catalog, "core-subdermal-pocket"));
        assertEquals("Экзоскелет", categoryOf(catalog, "core-sigma-frame"));
        assertEquals("Экзоскелет", categoryOf(catalog, "core-beta-frame"));
        var elf4nt = catalog.stream()
                .filter(item -> item.id().equals("chrome-elf4nt"))
                .findFirst()
                .orElseThrow();
        assertEquals("Экзоскелет", elf4nt.category());
        assertFalse(elf4nt.isCyberware());
        assertTrue(catalog.stream().noneMatch(item -> item.category().equals("Киберимплант")));
        assertTrue(catalog.stream()
                .filter(CatalogItem::isCyberware)
                .allMatch(item -> !item.category().isBlank()));
        assertTrue(catalog.stream()
                .filter(CatalogItem::isCyberware)
                .allMatch(item -> item.humanityLoss() == 0
                        || !DiceRoller.humanityLossNotation(item.humanityLoss()).isBlank()));
    }

    @Test
    void includesEveryCoreItemShownInReferenceTables() {
        var catalog = CatalogRepository.load();
        var catalogIds = catalog.stream().map(CatalogItem::id).collect(java.util.stream.Collectors.toSet());

        assertEquals("Модификация", categoryOf(catalog, "core-smartgun-link"));
        assertEquals("Оружие", categoryOf(catalog, "core-cowboy-u56"));
        assertEquals("Оружие", categoryOf(catalog, "core-tsunami-helix"));
        assertEquals("Снаряжение", categoryOf(catalog, "core-battle-glove"));
        assertTrue(catalogIds.containsAll(Set.of(
                "core-medium-pistol", "core-heavy-pistol", "core-very-heavy-pistol", "core-smg",
                "core-heavy-smg", "core-shotgun", "core-assault-rifle", "core-sniper", "core-bow",
                "core-crossbow", "core-grenade-launcher", "core-rocket-launcher",
                "core-cowboy-u56", "core-dartgun", "core-stun-baton", "core-shrieker", "core-microwaver",
                "core-taser", "core-flamethrower", "core-air-pistol", "core-hurricane", "core-mono-three",
                "core-malorian-3516", "core-rheinmetall-emg86", "core-tsunami-helix"
        )));
        assertEquals(8, catalog.stream()
                .filter(item -> item.source().equals("Core") && item.category().equals("Модификация"))
                .count());
        var expectedCyberwareCounts = Map.ofEntries(
                Map.entry("Стилевые импланты", 7L),
                Map.entry("Нейроимплант", 12L),
                Map.entry("Система кибераудио", 12L),
                Map.entry("Киберглаз", 13L),
                Map.entry("Киберрука", 19L),
                Map.entry("Кибернога", 7L),
                Map.entry("Киберрука/Кибернога", 4L),
                Map.entry("Внутренние киберимпланты", 13L),
                Map.entry("Внешние киберимпланты", 4L),
                Map.entry("Боргимплант", 3L),
                Map.entry("Экзоскелет", 2L)
        );
        expectedCyberwareCounts.forEach((category, expected) -> assertEquals(expected,
                catalog.stream()
                        .filter(item -> item.source().equals("Core") && item.category().equals(category))
                        .count(),
                category));
    }
}
