package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.*;
import io.github.spechurkin.red_companion.model.CharacterData;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.interactive.form.PDTextField;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

final class PdfExportServiceTest {
    private static CharacterData sampleCharacter() {
        var character = new CharacterData();
        character.setName("Валери");
        character.setHandle("V");
        character.setAvatarImage(Base64.getDecoder().decode(
                "iVBORw0KGgoAAAANSUhEUgAAACgAAAA8CAIAAACb22+3AAABL0lEQVR4nO3ZLw/CMBAF8LcXMGgQaNCY6X366Rk0fALQGASIhWXZP+6uodeFPdWsHZdfB/QC2XZ/gEfoUhVL4YhhzGL/XXg1ePVWrevBNbe/9LGs6sG2OEnFu/xZDw7VT6oixWd8/WyyAd1wL8XooyKcwok5G1rCRaJi6NFCLtIVQ4OWc5G0GDK0iovUxfiG1nIxAzHG0QYutOJ+bVtVzGOr+2gzF3MS44POHnYuZiZGi/vaGPtQwik03NO8mWuurQUmnELtDe3PbkgLTDiFqtX9ryozmiFVQ2oTTqFw3fR5YEATTqFkkeT406IJp/DrCvlpr0ITTuH0tLa5kaMJp3BiztbLCdGEUzg2EdK6StCEUzh49V6eQ1rXNrr5dbKTbPlPIlYYrVInS+FocdvqN56hdhnmURmuAAAAAElFTkSuQmCC"
        ));
        character.setRoles(List.of(new RoleEntry("Соло", 4), new RoleEntry("Техник", 2)));
        character.getStats().put("РЕА", 8);
        character.getSkills().put("handgun", 5);
        character.setCurrentHp(31);
        character.setCurrentHumanity(47);
        character.setImprovementPoints(120);
        character.setArmorHead(7);
        character.setArmorBody(11);
        character.setBiography("<html><body><p>Родилась в Найт-Сити.</p><p>Любит скорость.</p></body></html>");
        character.setNotes("<html><body>Встреча в «Атлантиде».</body></html>");

        var weapon = new WeaponEntry();
        weapon.setName("Тяжёлый пистолет");
        weapon.setSkill("Пистолеты");
        weapon.setDamage("3d6");
        weapon.setMagazine("8");
        weapon.setRateOfFire(2);
        weapon.setSource("Core, стр. 93");
        character.getWeapons().add(weapon);

        var item = new OwnedItem();
        item.setName("Агент");
        item.setCategory("Снаряжение");
        item.setQuantity(1);
        item.setEquipped(true);
        item.setPrice(100);
        item.setSource("Core, стр. 101");
        character.getInventory().add(item);

        for (String category : List.of(
                "Нейроимплант", "Система кибераудио", "Киберглаз", "Киберрука", "Кибернога",
                "Внутренние киберимпланты", "Внешние киберимпланты", "Стилевые импланты",
                "Боргимплант", "Экзоскелет"
        )) {
            var cyberware = new CyberwareEntry();
            cyberware.setName(category.equals("Нейроимплант") ? "Нейролинк" : category);
            cyberware.setCategory(category);
            cyberware.setHumanityLoss(7);
            cyberware.setPrice(500);
            cyberware.setSource("Core");
            cyberware.setInstalled(true);
            character.getCyberware().add(cyberware);
        }
        return character;
    }

    private static String value(Object field) {
        return ((PDTextField) field).getValue();
    }

    @Test
    void exportsCharacterDataToInteractiveRussianTemplate() throws Exception {
        CharacterData character = sampleCharacter();
        Path exported = new PdfExportService().export(character, Path.of("target", "pdf-test", "Валери.pdf"));

        assertTrue(exported.toFile().isFile());
        try (var document = Loader.loadPDF(exported.toFile())) {
            assertEquals(7, document.getNumberOfPages());
            var form = document.getDocumentCatalog().getAcroForm();
            assertEquals("Валери", value(form.getField("Имя")));
            assertEquals("V", value(form.getField("Прозвище")));
            assertEquals("Соло, Техник", value(form.getField("Роль")));
            assertEquals("6", value(form.getField("ИНТ")));
            assertEquals("8", value(form.getField("РЕФ")));
            assertEquals("5", value(form.getField("Короткоствольное_оружие")));
            assertEquals("13", value(form.getField("ОСН_Короткоствольное_оружие")));
            assertEquals("Тяжёлый пистолет", value(form.getField("Оружие_1")));
            assertEquals("Агент", value(form.getField("Снаряжение_1")));
            assertEquals("Нейролинк", value(form.getField("Опция_нейролинк_1")));
            assertEquals("2 550 eb", value(form.getField("Деньги")));
            assertEquals("Родилась в Найт-Сити.\nЛюбит скорость.", value(form.getField("Ролевое_становление")));
            assertFalse(form.getField("Имя").getWidgets().isEmpty());
            assertTrue(form.getField("Изображение1_af_image").getWidgets().getFirst().isHidden());
        }
    }

    @Test
    void convertsEditorHtmlToReadablePdfText() {
        assertEquals(
                "Первая строка\nВторая & третья",
                PdfExportService.plainText("<html><body><p>Первая строка</p><div>Вторая &amp; третья</div></body></html>")
        );
    }
}
