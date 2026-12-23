package com.svyat.red_companion.service;

import com.svyat.red_companion.model.*;
import com.svyat.red_companion.model.CharacterData;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.interactive.form.PDTextField;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.PropertyResourceBundle;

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
    void exportsSpecializationsUsingTheApplicationResources(@TempDir Path directory) throws Exception {
        var character = new CharacterData();
        character.getSkills().put("science:Физика", 4);
        try (var english = getClass().getResourceAsStream("/com/svyat/red_companion/messages.properties");
             var russian = getClass().getResourceAsStream("/com/svyat/red_companion/messages_ru.properties")) {
            var service = new PdfExportService();
            Path en = service.export(character, directory.resolve("en.pdf"), new PropertyResourceBundle(english));
            Path ru = service.export(character, directory.resolve("ru.pdf"), new PropertyResourceBundle(russian));
            try (var enDocument = Loader.loadPDF(en.toFile()); var ruDocument = Loader.loadPDF(ru.toFile())) {
                String enText = new PDFTextStripper().getText(enDocument);
                String ruText = new PDFTextStripper().getText(ruDocument);
                assertTrue(enText.contains("Additional skill specializations"));
                assertTrue(enText.contains("Level 4, Base 10"));
                assertTrue(ruText.contains("Дополнительные специализации навыков"));
                assertTrue(ruText.contains("Уровень 4, База 10"));
            }
        }
    }

    @Test
    void exportsAmmunitionToTheAmmunitionField() throws Exception {
        var character = new CharacterData();
        var entry = CatalogRepository.load().stream()
                .filter(item -> item.id().equals("core-ammo-expansive")).findFirst().orElseThrow();
        var ammunition = new OwnedItem(entry);
        ammunition.setQuantity(2);
        character.getInventory().add(ammunition);

        Path exported = new PdfExportService().export(character, Path.of("target", "pdf-test", "ammunition.pdf"));
        try (var document = Loader.loadPDF(exported.toFile())) {
            var form = document.getDocumentCatalog().getAcroForm();
            assertEquals("Экспансивные боеприпасы x2", value(form.getField("Боеприпасы")));
            assertFalse(value(form.getField("Снаряжение_1")).contains("Экспансивные"));
        }
    }

    @Test
    void exportsAllSpecializationsAcrossAdditionalPages() throws Exception {
        var character = new CharacterData();
        character.getSkills().put("language", 2);
        for (int i = 0; i < 50; i++) {
            character.getSkills().put("science:Дисциплина" + i, i % 10);
        }
        Path exported = new PdfExportService().export(character, Path.of("target", "pdf-test", "specializations.pdf"));
        try (var document = Loader.loadPDF(exported.toFile())) {
            assertEquals(9, document.getNumberOfPages());
            assertEquals("2", value(document.getDocumentCatalog().getAcroForm().getField("Язык_1")));
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Наука (Дисциплина0)"));
            assertTrue(text.contains("Наука (Дисциплина49)"));
        }
    }

    @Test
    void exportsCjkAndUnsupportedGlyphSpecializationsSafely(@TempDir Path directory) throws Exception {
        var character = new CharacterData();
        character.getSkills().put("language:日本語", 4);
        character.getSkills().put("language:中文", 3);
        character.getSkills().put("language:한국어", 2);
        character.getSkills().put("martial_arts:空手😀", 5);
        try (var russian = getClass().getResourceAsStream("/com/svyat/red_companion/messages_ru.properties")) {
            Path exported = new PdfExportService().export(
                    character,
                    directory.resolve("cjk.pdf"),
                    new PropertyResourceBundle(russian)
            );
            try (var document = Loader.loadPDF(exported.toFile())) {
                String text = new PDFTextStripper().getText(document);
                assertTrue(text.contains("Дополнительные специализации навыков"));
                assertTrue(text.contains("Язык ("));
                assertTrue(text.contains("Боевые искусства ("));
                if (System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("win")) {
                    assertTrue(text.contains("日本語"), "Expected Japanese glyphs with Windows CJK font fallback");
                    assertTrue(text.contains("中文"), "Expected Chinese glyphs with Windows CJK font fallback");
                    assertTrue(text.contains("한국어"), "Expected Korean glyphs with Windows CJK font fallback");
                    assertTrue(text.contains("空手"), "Expected Kanji glyphs with Windows CJK font fallback");
                }
            }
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
