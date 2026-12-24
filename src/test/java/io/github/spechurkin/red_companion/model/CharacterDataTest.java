package io.github.spechurkin.red_companion.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CharacterDataTest {
    @Test
    void calculatesDerivedValuesFromBodyWillAndEmpathy() {
        var character = new CharacterData();
        character.getStats().put("ТЕЛ", 5);
        character.getStats().put("ВОЛ", 6);
        character.getStats().put("ЭМП", 7);

        assertEquals(40, character.maximumHp());
        assertEquals(20, character.seriouslyWoundedThreshold());
        assertEquals(70, character.maximumHumanity());
    }

    @Test
    void installedCyberwareReducesMaximumHumanity() {
        var character = new CharacterData();
        var cyberware = new CyberwareEntry();
        cyberware.setHumanityLoss(7);
        cyberware.setInstalled(true);
        character.getCyberware().add(cyberware);

        assertEquals(58, character.maximumHumanity());
    }

    @Test
    void installedBorgwareReducesMaximumHumanityByFour() {
        var character = new CharacterData();
        var borgware = new CyberwareEntry();
        borgware.setCategory("Боргимплант");
        borgware.setHumanityLoss(14);
        borgware.setInstalled(true);
        character.getCyberware().add(borgware);

        assertEquals(56, character.maximumHumanity());
    }

    @Test
    void installedExoskeletonReducesMaximumHumanityByFour() {
        var character = new CharacterData();
        var exoskeleton = new CyberwareEntry();
        exoskeleton.setCategory("Экзоскелет");
        exoskeleton.setHumanityLoss(14);
        exoskeleton.setInstalled(true);
        character.getCyberware().add(exoskeleton);

        assertEquals(56, character.maximumHumanity());
    }

    @Test
    void elf4ntDoesNotReduceMaximumHumanityEvenInLegacyCyberwareData() {
        var character = new CharacterData();
        var elf4nt = new CyberwareEntry();
        elf4nt.setCatalogId("chrome-elf4nt");
        elf4nt.setCategory("Экзоскелет");
        elf4nt.setHumanityLoss(14);
        elf4nt.setInstalled(true);
        character.getCyberware().add(elf4nt);

        assertEquals(60, character.maximumHumanity());
    }

    @Test
    void zeroLossImplantsDoNotReduceMaximumHumanity() {
        var character = new CharacterData();
        for (String category : List.of("Стилевые импланты", "Нейроимплант", "Боргимплант", "Экзоскелет")) {
            var implant = new CyberwareEntry();
            implant.setCategory(category);
            implant.setHumanityLoss(0);
            implant.setInstalled(true);
            character.getCyberware().add(implant);
        }
        assertEquals(60, character.maximumHumanity());
    }

    @Test
    void uninstalledImplantsDoNotReduceMaximumHumanity() {
        var character = new CharacterData();
        var implant = new CyberwareEntry();
        implant.setCategory("Боргимплант");
        implant.setHumanityLoss(14);
        character.getCyberware().add(implant);
        assertEquals(60, character.maximumHumanity());
    }

    @Test
    void supportsSeveralRolesWithIndependentRanks() {
        var character = new CharacterData();
        character.getRoles().add(new RoleEntry("Нетраннер", 2));

        assertEquals(2, character.getRoles().size());
        assertEquals("Соло", character.getRoles().getFirst().getRole());
        assertEquals(4, character.getRoles().getFirst().getRank());
        assertEquals("Нетраннер", character.getRoles().getLast().getRole());
        assertEquals(2, character.getRoles().getLast().getRank());
    }

    @Test
    void replacingRolesRepeatedlyDoesNotRestoreOrDuplicateTheLegacyRole() {
        var character = new CharacterData();
        var roles = List.of(
                new RoleEntry("Нетраннер", 4),
                new RoleEntry("Техник", 1),
                new RoleEntry("Нетраннер", 7)
        );

        character.setRoles(roles);
        character.setRoles(roles);

        assertEquals(2, character.getRoles().size());
        assertEquals("Нетраннер", character.getRoles().getFirst().getRole());
        assertEquals(4, character.getRoles().getFirst().getRank());
        assertEquals("Техник", character.getRoles().getLast().getRole());
    }

    @Test
    void treatsNullMapValuesAsZero() {
        var character = new CharacterData();
        character.getStats().put("ТЕЛ", null);
        character.getSkills().put("handgun", null);

        assertEquals(0, character.stat("ТЕЛ"));
        assertEquals(0, character.skill("handgun"));
    }
}
