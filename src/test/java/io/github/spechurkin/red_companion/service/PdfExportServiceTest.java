package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.*;
import io.github.spechurkin.red_companion.model.CharacterData;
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
        weapon.setSkill("Короткоствольное оружие");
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
            assertEquals("Боевое чутьё, Создатель", value(form.getField("Ролевой навык")));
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
        character.getSkills().put("science:Химия", 3);
        character.getSkills().put("science:Биология", 2);
        try (var english = getClass().getResourceAsStream("/io/github/spechurkin/red_companion/messages.properties");
             var russian = getClass().getResourceAsStream("/io/github/spechurkin/red_companion/messages_ru.properties")) {
            var service = new PdfExportService();
            Path en = service.export(character, directory.resolve("en.pdf"), new PropertyResourceBundle(english));
            Path ru = service.export(character, directory.resolve("ru.pdf"), new PropertyResourceBundle(russian));
            try (var enDocument = Loader.loadPDF(en.toFile()); var ruDocument = Loader.loadPDF(ru.toFile())) {
                var ruForm = ruDocument.getDocumentCatalog().getAcroForm();
                assertEquals("Физика", value(ruForm.getField("Дисциплина_1")));
                assertEquals("4", value(ruForm.getField("Наука_1")));
                assertEquals("10", value(ruForm.getField("ОСН_Наука_1")));
                assertEquals("Химия", value(ruForm.getField("Дисциплина_2")));
                assertEquals("3", value(ruForm.getField("Наука_2")));
                assertEquals("9", value(ruForm.getField("ОСН_Наука_2")));
                String enText = new PDFTextStripper().getText(enDocument);
                String ruText = new PDFTextStripper().getText(ruDocument);
                assertTrue(enText.contains("Additional skill specializations"));
                assertTrue(enText.contains("Level 2, Base 8"));
                assertTrue(ruText.contains("Дополнительные специализации навыков"));
                assertTrue(ruText.contains("Уровень 2, База 8"));
            }
        }
    }

    @Test
    void exportsSpecializableSkillCountsDefaultsLastAndMinMartialArts(@TempDir Path directory) throws Exception {
        var service = new PdfExportService();
        // 1..4 languages (row 1 is static Streetslang in the template, never duplicated into Язык_1_1)
        for (int count = 1; count <= 4; count++) {
            var character = new CharacterData();
            character.getSkills().put("language", 2);
            if (count >= 2) character.getSkills().put("language:Японский", 4);
            if (count >= 3) character.getSkills().put("language:Английский", 3);
            if (count >= 4) character.getSkills().put("language:Испанский", 5);
            Path pdf = service.export(character, directory.resolve("lang_" + count + ".pdf"));
            try (var doc = Loader.loadPDF(pdf.toFile())) {
                var form = doc.getDocumentCatalog().getAcroForm();
                assertEquals("2", value(form.getField("Язык_1")));
                assertEquals("8", value(form.getField("ОСН_Язык_1")));
                assertEquals(count >= 2 ? "Японский" : "", value(form.getField("Язык_1_1")));
                assertEquals(count >= 2 ? "4" : "0", value(form.getField("Язык_2")));
                assertEquals(count >= 2 ? "10" : "0", value(form.getField("ОСН_Язык_2")));
                assertEquals(count >= 3 ? "Английский" : "", value(form.getField("Язык_2_1")));
                assertEquals(count >= 3 ? "3" : "0", value(form.getField("Язык_3")));
                assertEquals(count >= 3 ? "9" : "0", value(form.getField("ОСН_Язык_2_1")));
                assertEquals(count <= 3 ? 7 : 8, doc.getNumberOfPages());
                if (count == 4) {
                    String extra = new PDFTextStripper().getText(doc);
                    assertTrue(extra.contains("Язык (Испанский)"));
                    assertFalse(extra.contains("Язык (Японский)"));
                }
            }
        }

        // 1..4 local expert ("Твой дом" always last occupied slot, 4th overflows)
        for (int count = 1; count <= 4; count++) {
            var character = new CharacterData();
            character.getSkills().put("local_expert", 2);
            if (count >= 2) character.getSkills().put("local_expert:Уотсон", 4);
            if (count >= 3) character.getSkills().put("local_expert:Хейвуд", 3);
            if (count >= 4) character.getSkills().put("local_expert:Уэстбрук", 5);
            Path pdf = service.export(character, directory.resolve("local_" + count + ".pdf"));
            try (var doc = Loader.loadPDF(pdf.toFile())) {
                var form = doc.getDocumentCatalog().getAcroForm();
                int defaultRow = Math.min(count, 3);
                assertEquals("Твой дом", value(form.getField("Район_" + defaultRow)));
                assertEquals("2", value(form.getField("Знание_района_" + defaultRow)));
                assertEquals("8", value(form.getField("ОСН_Знание_района_" + defaultRow)));
                if (count >= 2) assertEquals("Уотсон", value(form.getField("Район_1")));
                if (count >= 3) assertEquals("Хейвуд", value(form.getField("Район_2")));
                assertEquals(count <= 3 ? 7 : 8, doc.getNumberOfPages());
                if (count == 4) {
                    assertTrue(new PDFTextStripper().getText(doc).contains("Знание района (Уэстбрук)"));
                }
            }
        }

        // 0..3 science and play_instrument (no synthetic default rows; 2 fit on page 1, 3rd overflows)
        for (int count = 0; count <= 3; count++) {
            var character = new CharacterData();
            if (count >= 1) {
                character.getSkills().put("science:Астрономия", 5);
                character.getSkills().put("play_instrument:Скрипка", 10);
            }
            if (count >= 2) {
                character.getSkills().put("science:Физика", 4);
                character.getSkills().put("play_instrument:Гитара", 5);
            }
            if (count >= 3) {
                character.getSkills().put("science:Химия", 3);
                character.getSkills().put("play_instrument:Синтезатор", 3);
            }
            Path pdf = service.export(character, directory.resolve("two_slot_" + count + ".pdf"));
            try (var doc = Loader.loadPDF(pdf.toFile())) {
                var form = doc.getDocumentCatalog().getAcroForm();
                assertEquals(count >= 1 ? "Астрономия" : "", value(form.getField("Дисциплина_1")));
                assertEquals(count >= 1 ? "5" : "0", value(form.getField("Наука_1")));
                assertEquals(count >= 1 ? "11" : "0", value(form.getField("ОСН_Наука_1")));
                assertEquals(count >= 2 ? "Физика" : "", value(form.getField("Дисциплина_2")));
                assertEquals(count >= 2 ? "4" : "0", value(form.getField("Наука_2")));
                assertEquals(count >= 2 ? "10" : "0", value(form.getField("ОСН_Наука_2")));
                assertEquals(count >= 1 ? "Скрипка" : "", value(form.getField("Инструмент_1")));
                assertEquals(count >= 1 ? "10" : "0", value(form.getField("Игра_на_инструменте_1")));
                assertEquals(count >= 1 ? "16" : "0", value(form.getField("ОСН_Игра_на_инструменте_1")));
                assertEquals(count >= 2 ? "Гитара" : "", value(form.getField("Инструмент_2")));
                assertEquals(count >= 2 ? "5" : "0", value(form.getField("Игра_на_инструменте_2")));
                assertEquals(count >= 2 ? "11" : "0", value(form.getField("ОСН_Игра_на_инструменте_2")));
                assertEquals(count <= 2 ? 7 : 8, doc.getNumberOfPages());
                if (count == 3) {
                    String extra = new PDFTextStripper().getText(doc);
                    assertTrue(extra.contains("Наука (Химия)"));
                    assertTrue(extra.contains("Игра на инструменте (Синтезатор)"));
                }
            }
        }

        // Martial arts uses minimum subskill level (and keeps all subskills on the overflow page)
        var martial = new CharacterData();
        martial.getSkills().put("martial_arts", 0);
        martial.getSkills().put("martial_arts:Карате", 3);
        martial.getSkills().put("martial_arts:Айкидо", 6);
        try (var doc = Loader.loadPDF(service.export(martial, directory.resolve("ma.pdf")).toFile())) {
            var form = doc.getDocumentCatalog().getAcroForm();
            assertEquals("3", value(form.getField("Боевые_искусства")));
            assertEquals("9", value(form.getField("ОСН_Боевые_искусства")));
            String extra = new PDFTextStripper().getText(doc);
            assertTrue(extra.contains("Боевые искусства (Карате)"));
            assertTrue(extra.contains("Боевые искусства (Айкидо)"));
        }

        var martialLower = new CharacterData();
        martialLower.getSkills().put("martial_arts", 2);
        martialLower.getSkills().put("martial_arts:Дзюдо", 4);
        martialLower.getSkills().put("martial_arts:Таэквондо", 1);
        try (var doc = Loader.loadPDF(service.export(martialLower, directory.resolve("ma_low.pdf")).toFile())) {
            var form = doc.getDocumentCatalog().getAcroForm();
            assertEquals("1", value(form.getField("Боевые_искусства")));
            assertEquals("7", value(form.getField("ОСН_Боевые_искусства")));
        }

        var martialBaseOnly = new CharacterData();
        martialBaseOnly.getSkills().put("martial_arts", 4);
        try (var doc = Loader.loadPDF(service.export(martialBaseOnly, directory.resolve("ma_base.pdf")).toFile())) {
            assertEquals(7, doc.getNumberOfPages());
            assertEquals("4", value(doc.getDocumentCatalog().getAcroForm().getField("Боевые_искусства")));
        }
    }

    @Test
    void exportsDefaultSpecializationKeysWithoutDuplicatingRows(@TempDir Path directory) throws Exception {
        var character = new CharacterData();
        character.getStats().put("ИНТ", 7);
        character.getStats().put("ТЕХ", 3);
        character.getSkills().put("language", 0);
        character.getSkills().put("language:Уличный сленг", 5);
        character.getSkills().put("language:Английский", 4);
        character.getSkills().put("local_expert", 0);
        character.getSkills().put("local_expert:Твой дом", 10);

        Path pdf = new PdfExportService().export(character, directory.resolve("design_save.pdf"));
        try (var doc = Loader.loadPDF(pdf.toFile())) {
            assertEquals(7, doc.getNumberOfPages());
            var form = doc.getDocumentCatalog().getAcroForm();
            assertEquals("5", value(form.getField("Язык_1")));
            assertEquals("12", value(form.getField("ОСН_Язык_1")));
            assertEquals("Английский", value(form.getField("Язык_1_1")));
            assertEquals("4", value(form.getField("Язык_2")));
            assertEquals("11", value(form.getField("ОСН_Язык_2")));
            assertEquals("", value(form.getField("Язык_2_1")));
            assertEquals("0", value(form.getField("Язык_3")));
            assertEquals("0", value(form.getField("ОСН_Язык_2_1")));
            assertEquals("Твой дом", value(form.getField("Район_1")));
            assertEquals("10", value(form.getField("Знание_района_1")));
            assertEquals("17", value(form.getField("ОСН_Знание_района_1")));
            assertEquals("", value(form.getField("Район_2")));
            assertEquals("0", value(form.getField("Знание_района_2")));
            assertEquals("0", value(form.getField("ОСН_Знание_района_2")));
            assertEquals("", value(form.getField("Дисциплина_1")));
            assertEquals("0", value(form.getField("Наука_1")));
            assertEquals("0", value(form.getField("ОСН_Наука_1")));
            assertEquals("", value(form.getField("Инструмент_1")));
            assertEquals("0", value(form.getField("Игра_на_инструменте_1")));
            assertEquals("0", value(form.getField("ОСН_Игра_на_инструменте_1")));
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
            var form = document.getDocumentCatalog().getAcroForm();
            assertEquals("2", value(form.getField("Язык_1")));
            assertEquals("Дисциплина0", value(form.getField("Дисциплина_1")));
            assertEquals("Дисциплина1", value(form.getField("Дисциплина_2")));
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Наука (Дисциплина2)"));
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
        try (var russian = getClass().getResourceAsStream("/io/github/spechurkin/red_companion/messages_ru.properties")) {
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

    @Test
    void exportsEffectiveWeaponBaseSanitizesOverflowAndClampsEdgeFields(@TempDir Path directory) throws Exception {
        var character = new CharacterData();
        character.getStats().put("ИНТ", 6);
        character.getStats().put("ЛВК", 7);
        character.getSkills().put("language:Уличный сленг", 5);
        character.getSkills().put("martial_arts:Карате", 3);
        character.getSkills().put("martial_arts:Айкидо", 6);
        character.getSkills().put("science:A\u0007B\tC", 2);
        character.getSkills().put("science:D\nE", 1);

        var languageWeapon = new WeaponEntry();
        languageWeapon.setName("Кодовая фраза");
        languageWeapon.setSkill("Язык");
        character.getWeapons().add(languageWeapon);

        var martialWeapon = new WeaponEntry();
        martialWeapon.setName("Ката");
        martialWeapon.setSkill("Боевые искусства");
        character.getWeapons().add(martialWeapon);

        var ammo = new OwnedItem();
        ammo.setCategory("Боеприпасы");
        ammo.setQuantity(2);
        character.getInventory().add(ammo);

        var humanityField = CharacterData.class.getDeclaredField("currentHumanity");
        humanityField.setAccessible(true);
        humanityField.setInt(character, -10);

        var bundle = new java.util.ListResourceBundle() {
            @Override
            protected Object[][] getContents() {
                return new Object[][]{
                        {"skills.specialization.pdf.title", "Extra\nTitle\u0007—Test"},
                        {"skills.specialization.pdf.level", "Level"},
                        {"skills.specialization.pdf.base", "Base"}
                };
            }
        };

        Path pdf = new PdfExportService().export(character, directory.resolve("edges.pdf"), bundle);
        try (var document = Loader.loadPDF(pdf.toFile())) {
            var form = document.getDocumentCatalog().getAcroForm();
            assertEquals("11", value(form.getField("Основа_навыка_оружия_1")));
            assertEquals("10", value(form.getField("Основа_навыка_оружия_2")));
            assertEquals("0", value(form.getField("ЭМП1")));
            assertEquals(" x2", value(form.getField("Боеприпасы")));
            String text = new PDFTextStripper().getText(document);
            assertTrue(text.contains("Extra Title-Test"));
            assertTrue(text.contains("Боевые искусства (Карате)"));
        }
    }
}
