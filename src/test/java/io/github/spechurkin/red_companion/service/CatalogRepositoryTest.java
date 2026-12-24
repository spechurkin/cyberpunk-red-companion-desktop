package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.CatalogItem;
import io.github.spechurkin.red_companion.model.CharacterData;
import io.github.spechurkin.red_companion.model.CyberwareEntry;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.List;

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
    void catalogStyleImplantsDoNotLowerHumanityMaximum() {
        var catalog = CatalogRepository.load();
        var character = new CharacterData();
        catalog.stream().filter(item -> item.source().equals("Core") && item.category().equals("Стилевые импланты"))
                .forEach(item -> {
                    var implant = new CyberwareEntry(item);
                    implant.setInstalled(true);
                    character.getCyberware().add(implant);
                });
        var neuralLink = new CyberwareEntry(catalog.stream().filter(item -> item.id().equals("core-neural-link"))
                .findFirst().orElseThrow());
        neuralLink.setInstalled(true);
        character.getCyberware().add(neuralLink);
        assertEquals(58, character.maximumHumanity());
    }

    @Test
    void loadsCatalogFromAllThreeRussianSources() {
        var catalog = CatalogRepository.load();

        assertEquals(633, catalog.size());
        assertEquals(catalog.size(), catalog.stream().map(CatalogItem::id).distinct().count());
        assertTrue(catalog.stream().anyMatch(item -> item.source().equals("Core")));
        assertTrue(catalog.stream().anyMatch(item -> item.source().equals("Interface 2.5")));
        assertTrue(catalog.stream().anyMatch(item -> item.source().equals("Чёрный хром")));
        assertTrue(catalog.stream().allMatch(item -> !item.id().isBlank() && !item.name().isBlank()));
    }

    @Test
    void includesVerifiedPricesAddedItemsAndArmorSlots() {
        var items = CatalogRepository.load().stream()
                .collect(java.util.stream.Collectors.toMap(CatalogItem::id, item -> item));
        assertEquals(20, items.get("core-leather").price());
        assertEquals(1_000, items.get("core-bodyweight-suit").price());
        assertEquals(100, items.get("core-medium-armorjack").price());
        assertEquals(500, items.get("core-very-heavy-melee").price());
        assertEquals(100, items.get("chrome-chipvault").price());
        assertEquals("Крионасос", items.get("core-cryopump").name());
        assertEquals(357, items.get("core-cryopump").page());
        assertEquals("Железо кибердеки", items.get("interface-processing-whistle").category());
        assertEquals(291, items.get("interface-digital-gladiator").page());
        for (String id : List.of(
                "chrome-shower-in-a-can", "chrome-sovoil-lubricant", "chrome-triti-fizz",
                "chrome-arasaka-acid", "chrome-arasaka-fire", "chrome-arasaka-salt"
        )) {
            assertNotNull(items.get(id), id);
        }
        assertEquals(CatalogItem.ArmorSlot.HEAD, items.get("chrome-helmet").defaultArmorSlot());
        assertEquals(CatalogItem.ArmorSlot.BODY, items.get("core-light-armorjack").defaultArmorSlot());
        assertEquals(CatalogItem.ArmorSlot.BOTH, items.get("core-bodyweight-suit").defaultArmorSlot());
        assertEquals(CatalogItem.ArmorSlot.BOTH, items.get("chrome-bunker-gear").defaultArmorSlot());
        assertEquals(CatalogItem.ArmorSlot.BOTH, items.get("interface-hazmat").defaultArmorSlot());
        assertEquals(CatalogItem.ArmorSlot.NONE, items.get("core-medium-pistol").defaultArmorSlot());
    }

    @Test
    void includesEveryCoreFashionStyleAndItemAtItsListedPrice() {
        var catalog = CatalogRepository.load();
        var items = catalog.stream().collect(java.util.stream.Collectors.toMap(CatalogItem::id, item -> item));
        var parts = List.of("bottom", "top", "jacket", "shoes", "jewelry", "mirrorshades", "glasses", "contacts", "headwear");
        var styles = Map.ofEntries(
                Map.entry("bag-lady-chic", new int[]{20, 10, 20, 20, 20, 20, 10, 10, 10}),
                Map.entry("gang-colours", new int[]{50, 20, 50, 20, 50, 20, 20, 10, 10}),
                Map.entry("generic-chic", new int[]{50, 20, 50, 20, 50, 20, 20, 10, 10}),
                Map.entry("bohemian", new int[]{50, 20, 50, 50, 100, 50, 50, 10, 10}),
                Map.entry("leisurewear", new int[]{100, 20, 100, 50, 100, 50, 50, 20, 50}),
                Map.entry("nomad-leathers", new int[]{100, 20, 100, 100, 100, 50, 50, 20, 100}),
                Map.entry("asia-pop", new int[]{100, 20, 100, 100, 100, 100, 100, 100, 100}),
                Map.entry("urban-flash", new int[]{100, 20, 100, 100, 100, 100, 100, 100, 100}),
                Map.entry("businesswear", new int[]{500, 50, 500, 500, 5_000, 500, 500, 100, 500}),
                Map.entry("high-fashion", new int[]{1_000, 500, 1_000, 5_000, 5_000, 1_000, 1_000, 1_000, 5_000})
        );
        styles.forEach((style, prices) -> {
            for (int i = 0; i < parts.size(); i++) {
                String id = "core-fashion-" + style + "-" + parts.get(i);
                var item = items.get(id);
                assertNotNull(item, id);
                assertEquals("Одежда", item.category(), id);
                assertEquals("Core", item.source(), id);
                assertEquals(362, item.page(), id);
                assertEquals(prices[i], item.price(), id);
            }
        });
    }

    @Test
    void distinguishesExternalFramesFromImplantedCyberware() {
        var catalog = CatalogRepository.load();
        for (String id : List.of("core-external-frame-sigma", "core-external-frame-beta")) {
            var frame = catalog.stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow();
            assertEquals("Снаряжение", frame.category());
            assertFalse(frame.isCyberware());
            assertEquals(0, frame.price());
            assertTrue(frame.details().contains("без изменения ПЗ"));
        }
        var implanted = catalog.stream().filter(item -> item.id().equals("core-sigma-frame"))
                .findFirst().orElseThrow();
        assertTrue(implanted.isCyberware());
    }

    @Test
    void includesCoreStreetDrugsAndPreservesConflictingSmashDifficulty() {
        var catalog = CatalogRepository.load();
        Map<String, Integer> prices = Map.of(
                "core-drug-boost", 50, "core-drug-blue-glass", 20, "core-drug-synthcoke", 20,
                "core-drug-smash", 10, "core-drug-black-lace", 50
        );
        prices.forEach((id, price) -> {
            var item = catalog.stream().filter(value -> value.id().equals(id)).findFirst().orElseThrow();
            assertEquals("Уличные наркотики", item.category(), id);
            assertEquals(price, item.price(), id);
        });
        var smash = catalog.stream().filter(item -> item.id().equals("core-drug-smash")).findFirst().orElseThrow();
        assertTrue(smash.details().contains("таблице 15"));
        assertTrue(smash.details().contains("описании 17"));
    }

    @Test
    void includesCoreCyberdeckHardwareAndPrograms() {
        var catalog = CatalogRepository.load();
        var ids = catalog.stream().map(CatalogItem::id).collect(java.util.stream.Collectors.toSet());
        assertTrue(ids.containsAll(Set.of(
                "core-deck-krash-barrier", "core-deck-dna-lock", "core-deck-hardened-circuitry",
                "core-deck-insulated-wiring", "core-deck-backup-drive", "core-deck-range-extender",
                "core-program-speedy-gonzales", "core-program-eraser", "core-program-see-ya", "core-program-worm",
                "core-program-armor", "core-program-flak", "core-program-shield", "core-program-hellbolt",
                "core-program-banhammer", "core-program-deckkrash", "core-program-sword", "core-program-neuroripper",
                "core-program-nerves", "core-program-poison-flatline", "core-program-superglue",
                "core-program-hellhound", "core-program-asp", "core-program-will-o-wisp", "core-program-raven",
                "core-program-giant", "core-program-kraken", "core-program-lich", "core-program-scorpion",
                "core-program-skunk", "core-program-dragon", "core-program-sabretooth", "core-program-killer"
        )));
        assertEquals(6, catalog.stream().filter(item -> item.source().equals("Core")
                && item.category().equals("Железо кибердеки")).count());
        assertEquals(27, catalog.stream().filter(item -> item.source().equals("Core")
                && item.category().equals("Программа")).count());
        var dragon = catalog.stream().filter(item -> item.id().equals("core-program-dragon")).findFirst().orElseThrow();
        assertEquals(1_000, dragon.price());
        assertTrue(dragon.details().contains("ВСП 6, РЕА 4, АТК 6, ЗАЩ 6, ЦЕЛ 30"));
    }

    @Test
    void includesGeneralEquipmentFromCoreBook() {
        var catalog = CatalogRepository.load();
        var ids = catalog.stream().map(CatalogItem::id).collect(java.util.stream.Collectors.toSet());
        assertTrue(ids.containsAll(Set.of(
                "core-active-earphones", "core-braindance-player", "core-rope", "core-video-camera",
                "core-drum-machine", "core-pocket-amplifier", "core-cyberdeck-excellent", "core-cyberdeck-poor",
                "core-hazmat-suit", "core-cryotank", "core-medscanner", "core-multitool", "core-lockpicks",
                "core-bedroll", "core-virtuality-goggles", "core-camping-gear", "core-radio-scanner",
                "core-respirator", "core-glow-paint", "core-smart-glasses", "core-mre", "core-tracker",
                "core-flare", "core-biotoxin-vial", "core-poison-vial", "core-glowstick",
                "core-scrambler-portable", "core-instrument"
        )));
        Map<String, Integer> prices = Map.of(
                "core-cyberdeck-poor", 100, "core-cyberdeck", 500, "core-cyberdeck-excellent", 1_000,
                "core-cryotank", 5_000, "core-medscanner", 1_000, "core-tracker", 500
        );
        prices.forEach((id, price) -> assertEquals(price, catalog.stream()
                .filter(item -> item.id().equals(id)).findFirst().orElseThrow().price(), id));
    }

    @Test
    void includesCoreAmmunitionAndCorrectedBlackChromeItems() {
        var catalog = CatalogRepository.load();
        Map<String, Integer> prices = Map.ofEntries(
                Map.entry("core-ammo-basic", 10), Map.entry("core-ammo-biotoxin", 500),
                Map.entry("core-ammo-poison", 100), Map.entry("core-ammo-armor-piercing", 100),
                Map.entry("core-ammo-smoke", 50), Map.entry("core-ammo-incendiary", 100),
                Map.entry("core-ammo-rubber", 10), Map.entry("core-ammo-flashbang", 100),
                Map.entry("core-ammo-tear-gas", 50), Map.entry("core-ammo-smart", 500),
                Map.entry("core-ammo-sleep", 500), Map.entry("core-ammo-expansive", 100),
                Map.entry("core-ammo-emp", 500)
        );
        prices.forEach((id, price) -> {
            var item = catalog.stream().filter(value -> value.id().equals(id)).findFirst().orElseThrow();
            assertEquals("Боеприпасы", item.category(), id);
            assertEquals("Core", item.source(), id);
            assertEquals(price, item.price(), id);
        });
        var mixer = catalog.stream().filter(item -> item.id().equals("chrome-drinkmaster")).findFirst().orElseThrow();
        assertEquals("Мастер напитков 3000", mixer.name());
        assertEquals(1_000, mixer.price());
        var scent = catalog.stream().filter(item -> item.id().equals("chrome-marking-scent")).findFirst().orElseThrow();
        assertEquals("Боеприпасы", scent.category());
        assertEquals(50, scent.price());
        assertTrue(scent.details().contains("12"));
    }

    @Test
    void assignsCyberwareToSpecificCategories() {
        var catalog = CatalogRepository.load();

        var tattoo = catalog.stream().filter(item -> item.id().equals("core-light-tattoo"))
                .findFirst().orElseThrow();
        assertTrue(tattoo.details().contains("трёх и более"));
        assertEquals(0, tattoo.humanityLoss());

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

    @Test
    void alignsWeaponSkillsAndVerifiedBookCorrectionsAcrossAllThreeSources() {
        var catalog = CatalogRepository.load();
        var byId = catalog.stream().collect(java.util.stream.Collectors.toMap(CatalogItem::id, item -> item));
        var skillNames = SkillRepository.all().stream()
                .map(io.github.spechurkin.red_companion.model.SkillDefinition::name)
                .collect(java.util.stream.Collectors.toSet());

        for (CatalogItem item : catalog) {
            if (!item.skill().isBlank()) {
                for (String part : item.skill().split("/")) {
                    assertTrue(skillNames.contains(part), item.id() + " has non-canonical skill: " + part);
                }
            }
        }

        // Core v1.3
        assertEquals("Керензиков", byId.get("core-kerenzikov").name());
        assertEquals("—", byId.get("core-dart-eye").damage());
        assertEquals("1", byId.get("core-dart-eye").magazine());
        assertEquals(364, byId.get("core-biomonitor").page());
        assertEquals(101, byId.get("core-tech-bag").page());
        assertEquals("Сумка техника", byId.get("core-tech-bag").name());
        assertEquals("Осколочный бронежилет", byId.get("core-flak").name());
        assertEquals("Metalgear®", byId.get("core-metalgear").name());
        assertEquals(349, byId.get("core-smartgun-link").page());
        assertEquals(350, byId.get("core-bayonet").page());

        // Black Chrome
        assertEquals("3d6", byId.get("chrome-one-shot-finger").damage());
        assertEquals("—", byId.get("chrome-dart-finger").damage());
        assertEquals("Длинноствольное оружие", byId.get("chrome-net-launcher").skill());
        assertEquals("Тяжёлое оружие", byId.get("chrome-bmg500").skill());
        assertEquals("3d6/2d6/5d6", byId.get("chrome-modfire").damage());
        assertEquals("8/30/25", byId.get("chrome-modfire").magazine());
        assertTrue(byId.get("chrome-patroller-law").details().contains("одноместный"));
        assertTrue(byId.get("chrome-monoguard").details().contains("Инородном теле"));

        // Interface 2.5
        assertEquals("Мешая напитки — верши судьбу", byId.get("interface-rule-drinks").name());
        assertEquals(316, byId.get("interface-rule-drinks").page());
        assertEquals(216, byId.get("interface-rule-garage").page());
        assertEquals(247, byId.get("interface-rule-lucky-solo").page());
        assertTrue(byId.get("interface-cuddlefish").details().contains("200 eb"));
    }
}
