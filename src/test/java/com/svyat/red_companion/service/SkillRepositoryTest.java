package com.svyat.red_companion.service;

import org.junit.jupiter.api.Test;

import java.text.Collator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SkillRepositoryTest {
    @Test
    void restoresIndependentSpecializationsAlongsideLegacySkills() {
        var levels = new LinkedHashMap<String, Integer>();
        levels.put("language", 2);
        levels.put("language:Японский", 4);
        levels.put("language:Английский", 6);
        levels.put("martial_arts:Карате", 3);
        levels.put("science:Физика", 5);
        levels.put("local_expert:Уотсон", 1);
        levels.put("play_instrument:Гитара", 7);
        levels.put("future_skill:value", 9);

        var skills = SkillRepository.forCharacter(levels);
        assertEquals(2, levels.get("language"));
        assertEquals(4, levels.get("language:Японский"));
        assertTrue(skills.stream().anyMatch(skill -> skill.name().equals("Язык (Японский)")));
        assertEquals(6, skills.stream().filter(skill -> skill.id().contains(":")).count());
        var martialArt = skills.stream().filter(skill -> skill.id().equals("martial_arts:Карате"))
                .findFirst().orElseThrow();
        assertEquals("ЛВК", martialArt.stat());
        assertEquals(2, martialArt.multiplier());
        assertFalse(martialArt.basic());
        assertEquals(9, levels.get("future_skill:value"));
    }

    @Test
    void groupsEachSpecializationDirectlyAfterItsParent() {
        var levels = new LinkedHashMap<String, Integer>();
        levels.put("language:Японский", 4);
        levels.put("science:Физика", 5);
        levels.put("language:Английский", 6);
        levels.put("science:  Химия ", 3);

        var ids = SkillRepository.forCharacter(levels).stream().map(skill -> skill.id()).toList();
        int language = ids.indexOf("language");
        int science = ids.indexOf("science");
        assertEquals(List.of("language", "language:Японский", "language:Английский"),
                ids.subList(language, language + 3));
        assertEquals(List.of("science", "science:Физика", "science:  Химия "),
                ids.subList(science, science + 3));
        assertEquals(3, levels.get("science:  Химия "));
    }

    @Test
    void keepsParentsBeforeChildrenInBothNameSortDirections() {
        var levels = new LinkedHashMap<String, Integer>();
        levels.put("science:Физика", 3);
        levels.put("science:Астрономия", 4);
        levels.put("language:Японский", 5);
        var skills = SkillRepository.forCharacter(levels);
        var collator = Collator.getInstance(Locale.forLanguageTag("ru"));
        var ascending = skills.stream().sorted(SkillRepository.nameComparator(collator, false))
                .map(skill -> skill.id()).toList();
        var descending = skills.stream().sorted(SkillRepository.nameComparator(collator, true).reversed())
                .map(skill -> skill.id()).toList();

        for (var ids : List.of(ascending, descending)) {
            int science = ids.indexOf("science");
            assertTrue(ids.subList(science + 1, science + 3).containsAll(List.of("science:Физика", "science:Астрономия")));
            assertEquals("language:Японский", ids.get(ids.indexOf("language") + 1));
        }
    }

    @Test
    void rejectsInvalidSpecializationsWithoutBreakingLegacyData() {
        assertThrows(IllegalArgumentException.class, () -> SkillRepository.specialization("handgun", "Heavy"));
        assertThrows(IllegalArgumentException.class, () -> SkillRepository.specialization("science", "  "));
        assertThrows(IllegalArgumentException.class, () -> SkillRepository.specialization("science", "x\ny"));
        assertThrows(IllegalArgumentException.class, () -> SkillRepository.specialization("science", "x".repeat(81)));
        assertEquals(SkillRepository.all().size(), SkillRepository.forCharacter(Map.of("science:", 1)).size());
    }
}
