package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.SkillDefinition;
import org.junit.jupiter.api.Test;

import java.text.Collator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class SkillRepositoryTest {
    @Test
    void specializableParentsAreSeparateAndNotStartingSkills() {
        List<String> specializableIds = SkillRepository.specializable().stream()
                .map(SkillDefinition::id)
                .toList();
        assertEquals(
                List.of("language", "local_expert", "science", "martial_arts", "play_instrument"),
                specializableIds
        );

        SkillDefinition language = SkillRepository.specializable().stream()
                .filter(skill -> skill.id().equals("language"))
                .findFirst()
                .orElseThrow();
        SkillDefinition localExpert = SkillRepository.specializable().stream()
                .filter(skill -> skill.id().equals("local_expert"))
                .findFirst()
                .orElseThrow();
        assertEquals("Язык", language.name());
        assertEquals("Знание района", localExpert.name());

        Map<String, Integer> starting = SkillRepository.startingSkills();
        for (String parentId : specializableIds) {
            assertFalse(starting.containsKey(parentId));
        }
        assertEquals(2, starting.get("language:Уличный сленг"));
        assertEquals(2, starting.get("local_expert:Твой дом"));
    }

    @Test
    void forCharacterIncludesDefaultSubskillsAndMigratesLegacyParentLevels() {
        var stored = new LinkedHashMap<String, Integer>();
        stored.put("language", 4);
        stored.put("local_expert", 3);
        stored.put("language:Английский", 5);
        stored.put("martial_arts", 2);
        stored.put("martial_arts:Бокс", 4);
        stored.put("future_skill:value", 9);

        var entries = SkillRepository.forCharacter(stored);
        var byId = new LinkedHashMap<String, SkillRepository.SkillEntry>();
        entries.forEach(entry -> byId.put(entry.definition().id(), entry));

        assertEquals(0, byId.get("language").level());
        assertEquals(0, byId.get("local_expert").level());
        assertEquals(0, byId.get("martial_arts").level());
        assertEquals(4, byId.get("language:Уличный сленг").level());
        assertEquals("Язык (Уличный сленг)", byId.get("language:Уличный сленг").definition().name());
        assertEquals(3, byId.get("local_expert:Твой дом").level());
        assertEquals("Знание района (Твой дом)", byId.get("local_expert:Твой дом").definition().name());
        assertEquals(5, byId.get("language:Английский").level());
        assertEquals(4, byId.get("martial_arts:Бокс").level());
        assertEquals("ЛВК", byId.get("martial_arts:Бокс").definition().stat());
        assertEquals(2, byId.get("martial_arts:Бокс").definition().multiplier());
        assertFalse(byId.get("martial_arts:Бокс").definition().basic());
        assertEquals(9, stored.get("future_skill:value"));

        assertFalse(SkillRepository.isRemovableSpecialization(byId.get("language").definition()));
        assertFalse(SkillRepository.isRemovableSpecialization(byId.get("language:Уличный сленг").definition()));
        assertFalse(SkillRepository.isRemovableSpecialization(byId.get("local_expert:Твой дом").definition()));
        assertTrue(SkillRepository.isRemovableSpecialization(byId.get("language:Английский").definition()));
        assertTrue(SkillRepository.isRemovableSpecialization(byId.get("martial_arts:Бокс").definition()));
    }

    @Test
    void forCharacterPrefersExplicitAndCaseVariantDefaultsWithoutDuplicates() {
        var stored = new LinkedHashMap<String, Integer>();
        stored.put("language", 2);
        stored.put("language:уличный сленг", 6);
        stored.put("local_expert", 2);
        stored.put("local_expert:Твой дом", 5);

        var entries = SkillRepository.forCharacter(stored);
        long languageSpecs = entries.stream()
                .filter(entry -> entry.definition().id().startsWith("language:"))
                .count();
        long localExpertSpecs = entries.stream()
                .filter(entry -> entry.definition().id().startsWith("local_expert:"))
                .count();
        assertEquals(1, languageSpecs);
        assertEquals(1, localExpertSpecs);
        assertEquals(6, entries.stream()
                .filter(entry -> entry.definition().id().equals("language:Уличный сленг"))
                .findFirst().orElseThrow().level());
        assertEquals(5, entries.stream()
                .filter(entry -> entry.definition().id().equals("local_expert:Твой дом"))
                .findFirst().orElseThrow().level());
    }

    @Test
    void effectiveSkillLevelResolvesDefaultSpecializationWithLegacyFallback() {
        assertEquals(4, SkillRepository.effectiveSkillLevel(Map.of("language:Уличный сленг", 4), "language"));
        assertEquals(3, SkillRepository.effectiveSkillLevel(Map.of("local_expert", 3), "local_expert"));
        assertEquals(5, SkillRepository.effectiveSkillLevel(
                Map.of("language", 2, "language:уличный сленг", 5),
                "language"
        ));
    }

    @Test
    void marksExactlyDefaultPlayerAndNpcSkillsAsBasic() {
        var entries = SkillRepository.forCharacter(Map.of("language:Английский", 4));
        var basicIds = entries.stream()
                .map(SkillRepository.SkillEntry::definition)
                .filter(SkillDefinition::basic)
                .map(SkillDefinition::id)
                .collect(Collectors.toSet());

        assertEquals(
                Set.of(
                        "athletics",
                        "brawling",
                        "concentration",
                        "conversation",
                        "education",
                        "evasion",
                        "first_aid",
                        "human_perception",
                        "language:Уличный сленг",
                        "local_expert:Твой дом",
                        "perception",
                        "persuasion",
                        "stealth"
                ),
                basicIds
        );
        assertEquals(SkillRepository.startingSkills().keySet(), basicIds);
    }

    @Test
    void groupsEachSpecializationDirectlyAfterItsParent() {
        var levels = new LinkedHashMap<String, Integer>();
        levels.put("language:Японский", 4);
        levels.put("science:Физика", 5);
        levels.put("language:Английский", 6);
        levels.put("science:  Химия ", 3);

        var ids = SkillRepository.forCharacter(levels).stream().map(entry -> entry.definition().id()).toList();
        int language = ids.indexOf("language");
        int science = ids.indexOf("science");
        assertEquals(List.of("language", "language:Уличный сленг", "language:Японский", "language:Английский"),
                ids.subList(language, language + 4));
        assertEquals(List.of("science", "science:Физика", "science:Химия"),
                ids.subList(science, science + 3));
        assertEquals(3, levels.get("science:  Химия "));
    }

    @Test
    void keepsParentsBeforeChildrenInBothNameSortDirections() {
        var levels = new LinkedHashMap<String, Integer>();
        levels.put("science:Физика", 3);
        levels.put("science:Астрономия", 4);
        levels.put("language:Японский", 5);
        var skills = SkillRepository.forCharacter(levels).stream()
                .map(SkillRepository.SkillEntry::definition)
                .toList();
        var collator = Collator.getInstance(Locale.forLanguageTag("ru"));
        var ascending = skills.stream().sorted(SkillRepository.nameComparator(collator, false))
                .map(SkillDefinition::id).toList();
        var descending = skills.stream().sorted(SkillRepository.nameComparator(collator, true).reversed())
                .map(SkillDefinition::id).toList();

        for (var ids : List.of(ascending, descending)) {
            int science = ids.indexOf("science");
            assertTrue(ids.subList(science + 1, science + 3).containsAll(List.of("science:Физика", "science:Астрономия")));
            int language = ids.indexOf("language");
            assertTrue(ids.subList(language + 1, language + 3)
                    .containsAll(List.of("language:Уличный сленг", "language:Японский")));
        }
    }

    @Test
    void rejectsInvalidSpecializationsWithoutBreakingLegacyData() {
        assertThrows(IllegalArgumentException.class, () -> SkillRepository.specialization("handgun", "Heavy"));
        assertThrows(IllegalArgumentException.class, () -> SkillRepository.specialization("science", "  "));
        assertThrows(IllegalArgumentException.class, () -> SkillRepository.specialization("science", "x\ny"));
        assertThrows(IllegalArgumentException.class, () -> SkillRepository.specialization("science", "x".repeat(81)));
        assertEquals(SkillRepository.all().size() + SkillRepository.defaultSpecializations().size(),
                SkillRepository.forCharacter(Map.of("science:", 1)).size());
        assertTrue(SkillRepository.isManagedSpecializationId("science:  Физика "));
        assertFalse(SkillRepository.isManagedSpecializationId(null));
        assertFalse(SkillRepository.isManagedSpecializationId("handgun:Heavy"));
        assertFalse(SkillRepository.isManagedSpecializationId("science:  "));
        assertFalse(SkillRepository.isManagedSpecializationId("science:x\ny"));
        assertFalse(SkillRepository.isManagedSpecializationId("science:" + "x".repeat(81)));
    }

    @Test
    void handlesNullSkillLevelsAndNullComparatorInputsSafely() {
        var stored = new LinkedHashMap<String, Integer>();
        stored.put("handgun", null);
        stored.put("language", null);
        stored.put("language:Уличный сленг", null);
        stored.put("science:Физика", null);

        var byId = SkillRepository.forCharacter(stored).stream()
                .collect(Collectors.toMap(entry -> entry.definition().id(), SkillRepository.SkillEntry::level));
        assertEquals(0, byId.get("handgun"));
        assertEquals(0, byId.get("language:Уличный сленг"));
        assertEquals(0, byId.get("science:Физика"));
        assertEquals(0, SkillRepository.effectiveSkillLevel(stored, "handgun"));
        assertEquals(0, SkillRepository.effectiveSkillLevel(stored, "language"));

        var collator = Collator.getInstance(Locale.forLanguageTag("ru"));
        SkillDefinition handgun = SkillRepository.all().stream()
                .filter(skill -> skill.id().equals("handgun")).findFirst().orElseThrow();
        var asc = SkillRepository.nameComparator(collator, false);
        var desc = SkillRepository.nameComparator(collator, true).reversed();
        assertEquals(0, asc.compare(null, null));
        assertEquals(0, desc.compare(null, null));
        assertTrue(asc.compare(handgun, null) < 0);
        assertTrue(asc.compare(null, handgun) > 0);
        assertTrue(desc.compare(handgun, null) < 0);
        assertTrue(desc.compare(null, handgun) > 0);
    }

    @Test
    void usesCanonicalCoreV13RussianSkillAndGroupNames() {
        var byId = SkillRepository.all().stream()
                .collect(Collectors.toMap(SkillDefinition::id, skill -> skill));
        assertEquals("Восприятие", byId.get("perception").name());
        assertEquals("Скрытие/обнаружение объекта", byId.get("conceal").name());
        assertEquals("Драка", byId.get("brawling").name());
        assertEquals("Холодное оружие", byId.get("melee").name());
        assertEquals("Короткоствольное оружие", byId.get("handgun").name());
        assertEquals("Длинноствольное оружие", byId.get("shoulder_arms").name());
        assertEquals("Луки и арбалеты", byId.get("archery").name());
        assertEquals("Автоогонь", byId.get("autofire").name());
        assertEquals("Взрывотехника", byId.get("demolitions").name());
        assertEquals("Парамедицина", byId.get("paramedic").name());
        assertEquals("Электроника/безопасность", byId.get("electronics").name());
        assertEquals("Творческие навыки", byId.get("acting").group());
        assertEquals("Навыки образования", byId.get("education").group());
        assertEquals("Навыки рукопашного боя", byId.get("martial_arts").group());
        assertEquals("Навыки боя на дистанции", byId.get("heavy_weapons").group());
    }
}
