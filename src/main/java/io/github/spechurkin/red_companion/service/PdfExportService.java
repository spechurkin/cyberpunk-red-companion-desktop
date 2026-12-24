package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.*;
import io.github.spechurkin.red_companion.model.CharacterData;
import org.apache.fontbox.ttf.OS2WindowsMetricsTable;
import org.apache.fontbox.ttf.OpenTypeFont;
import org.apache.fontbox.ttf.TTFParser;
import org.apache.fontbox.ttf.TTFTable;
import org.apache.fontbox.ttf.TrueTypeCollection;
import org.apache.fontbox.ttf.TrueTypeFont;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.io.RandomAccessReadBufferedFile;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.interactive.annotation.PDAnnotationWidget;
import org.apache.pdfbox.pdmodel.interactive.form.PDAcroForm;
import org.apache.pdfbox.pdmodel.interactive.form.PDCheckBox;
import org.apache.pdfbox.pdmodel.interactive.form.PDField;
import org.apache.pdfbox.pdmodel.interactive.form.PDTextField;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PdfExportService {
    static final String TEMPLATE_RESOURCE = "/io/github/spechurkin/red_companion/pdf/Чарник Kr45n1y.pdf";
    private static final String FONT_RESOURCE = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";
    private static final Pattern HTML_BREAK = Pattern.compile("(?i)<(?:br\\s*/?|/p|/div|/li|/h[1-6])\\s*>");
    private static final Pattern HTML_TAG = Pattern.compile("(?s)<[^>]*>");
    private static final Pattern HTML_HIDDEN = Pattern.compile("(?is)<(script|style)(?:\\s[^>]*)?>.*?</\\1\\s*>");
    private static final Pattern NUMERIC_ENTITY = Pattern.compile("&#(x[0-9a-fA-F]+|[0-9]+);");
    private static final Map<String, PdfSkillFields> SKILL_FIELDS = skillFields();
    private static final Map<String, String> ROLE_ABILITIES = Map.of(
            "Рокербой", "Харизматическое влияние",
            "Соло", "Боевое чутьё",
            "Нетраннер", "Интерфейс",
            "Техник", "Создатель",
            "Медтех", "Медицина",
            "Медиа", "Авторитетность",
            "Законник", "Подкрепление",
            "Менеджер", "Командная работа",
            "Кочевник", "Мото",
            "Фиксер", "Деловая хватка"
    );

    private static final List<SubskillSlot> LANGUAGE_SLOTS = List.of(
            new SubskillSlot("Язык_1_1", "Язык_2", "ОСН_Язык_2"),
            new SubskillSlot("Язык_2_1", "Язык_3", "ОСН_Язык_2_1")
    );
    private static final List<SubskillSlot> LOCAL_EXPERT_SLOTS = List.of(
            new SubskillSlot("Район_1", "Знание_района_1", "ОСН_Знание_района_1"),
            new SubskillSlot("Район_2", "Знание_района_2", "ОСН_Знание_района_2"),
            new SubskillSlot("Район_3", "Знание_района_3", "ОСН_Знание_района_3")
    );
    private static final List<SubskillSlot> SCIENCE_SLOTS = List.of(
            new SubskillSlot("Дисциплина_1", "Наука_1", "ОСН_Наука_1"),
            new SubskillSlot("Дисциплина_2", "Наука_2", "ОСН_Наука_2")
    );
    private static final List<SubskillSlot> PLAY_INSTRUMENT_SLOTS = List.of(
            new SubskillSlot("Инструмент_1", "Игра_на_инструменте_1", "ОСН_Игра_на_инструменте_1"),
            new SubskillSlot("Инструмент_2", "Игра_на_инструменте_2", "ОСН_Игра_на_инструменте_2")
    );
    private static final Set<String> SUBSKILL_MANAGED_SKILLS = Set.of("local_expert", "science", "play_instrument");

    private static FormFont installUnicodeFont(PDDocument document, PDAcroForm form) throws IOException {
        try (InputStream input = PDType0Font.class.getResourceAsStream(FONT_RESOURCE)) {
            if (input == null) {
                throw new IOException("Не найден встроенный шрифт для заполнения PDF.");
            }
            PDType0Font font = PDType0Font.load(document, input, false);
            PDResources resources = form.getDefaultResources();
            if (resources == null) {
                resources = new PDResources();
                form.setDefaultResources(resources);
            }
            COSName fontName = resources.add(font);
            String appearance = "/" + fontName.getName() + " 0 Tf 0 g";
            form.setDefaultAppearance(appearance);
            return new FormFont(font, appearance);
        }
    }

    private static void fillIdentity(PDAcroForm form, String appearance, CharacterData character) throws IOException {
        fillText(form, appearance, "Имя", character.getName());
        fillText(form, appearance, "Прозвище", character.getHandle());

        List<RoleEntry> roles = character.getRoles();
        fillText(form, appearance, "Роль", roles.stream().map(RoleEntry::getRole).toList());
        fillText(form, appearance, "Ролевой навык", roles.stream()
                .map(role -> ROLE_ABILITIES.getOrDefault(role.getRole(), role.getRole()))
                .toList());
        fillText(form, appearance, "Ранг_ролевой_навык", roles.stream()
                .map(role -> Integer.toString(role.getRank()))
                .toList(), "/");

        fillText(form, appearance, "Пункты_здоровья_1", character.getCurrentHp());
        fillText(form, appearance, "Пункты_здоровья", character.maximumHp());
        fillText(form, appearance, "Человечность_1", character.getCurrentHumanity());
        fillText(form, appearance, "Человечность", character.maximumHumanity());
        fillText(form, appearance, "Тяжёлое_ранение", character.seriouslyWoundedThreshold());
        fillText(form, appearance, "Спасбросок_от_смерти", character.stat("ТЕЛ"));
        fillText(form, appearance, "Очки_развития_1", character.getImprovementPoints());
        fillText(form, appearance, "Деньги", money(character.getCash()));
        fillText(form, appearance, "Заметки", plainText(character.getNotes()));
        fillText(form, appearance, "Ролевое_становление", plainText(character.getBiography()));
    }

    private static void fillStats(PDAcroForm form, String appearance, CharacterData character) throws IOException {
        fillText(form, appearance, "ИНТ", character.stat("ИНТ"));
        fillText(form, appearance, "РЕФ", character.stat("РЕА"));
        fillText(form, appearance, "ЛВК", character.stat("ЛВК"));
        fillText(form, appearance, "ТЕХ", character.stat("ТЕХ"));
        fillText(form, appearance, "КРУТ", character.stat("ХАР"));
        fillText(form, appearance, "ВОЛЯ", character.stat("ВОЛ"));
        fillText(form, appearance, "УДЧ1", character.stat("УДА"));
        fillText(form, appearance, "УДЧ", character.stat("УДА"));
        fillText(form, appearance, "СКО", character.stat("СКО"));
        fillText(form, appearance, "ТЕЛО", character.stat("ТЕЛ"));
        fillText(form, appearance, "ЭМП1", Math.min(character.stat("ЭМП"), Math.max(0, character.getCurrentHumanity() / 10)));
        fillText(form, appearance, "ЭМП", character.stat("ЭМП"));

        fillText(form, appearance, "ОС_броня_голова", character.getArmorHead());
        fillText(form, appearance, "ОС_броня_тело", character.getArmorBody());
        if (character.getArmorHead() > 0) {
            fillText(form, appearance, "Броня_голова", "Броня головы");
        }
        if (character.getArmorBody() > 0) {
            fillText(form, appearance, "Броня_тело", "Броня тела");
        }
    }

    private static List<SkillRepository.SkillEntry> fillSkills(
            PDAcroForm form, FormFont formFont, CharacterData character
    ) throws IOException {
        Map<String, List<SkillRepository.SkillEntry>> specializations = new LinkedHashMap<>();
        for (SkillRepository.SkillEntry entry : SkillRepository.forCharacter(character.getSkills())) {
            SkillDefinition skill = entry.definition();
            if (SkillRepository.isSpecialization(skill) && !SkillRepository.isDefaultSpecialization(skill)) {
                specializations.computeIfAbsent(SkillRepository.parentIdOf(skill), ignored -> new ArrayList<>())
                        .add(entry);
            }
        }

        String appearance = formFont.appearance();
        Map<String, SkillDefinition> baseSkills = new LinkedHashMap<>();
        for (SkillDefinition skill : SkillRepository.all()) {
            baseSkills.put(skill.id(), skill);
            if (SUBSKILL_MANAGED_SKILLS.contains(skill.id())) {
                continue;
            }
            PdfSkillFields fields = SKILL_FIELDS.get(skill.id());
            if (fields == null) {
                continue;
            }
            int level = skill.id().equals("martial_arts")
                    ? martialArtsLevel(character, specializations.getOrDefault("martial_arts", List.of()))
                    : SkillRepository.effectiveSkillLevel(character.getSkills(), skill.id());
            fillText(form, appearance, fields.level(), level);
            fillText(form, appearance, fields.base(), character.stat(skill.stat()) + level);
        }

        List<SkillRepository.SkillEntry> overflow = new ArrayList<>();
        // Row 1 of Language has static "Уличный слэнг" artwork, so only custom entries use the editable rows.
        fillSlots(form, formFont, character, LANGUAGE_SLOTS, LANGUAGE_SLOTS.size(),
                specializations.getOrDefault("language", List.of()), overflow);
        // Only Local Expert has an editable default subskill ("Твой дом"), placed directly after custom rows.
        SkillDefinition localExpert = baseSkills.get("local_expert");
        int localPlaced = fillSlots(form, formFont, character, LOCAL_EXPERT_SLOTS, LOCAL_EXPERT_SLOTS.size() - 1,
                specializations.getOrDefault("local_expert", List.of()), overflow);
        fillSubskillSlot(form, appearance, character, LOCAL_EXPERT_SLOTS.get(localPlaced),
                "Твой дом", localExpert.stat(),
                SkillRepository.effectiveSkillLevel(character.getSkills(), "local_expert"));
        fillSlots(form, formFont, character, SCIENCE_SLOTS, SCIENCE_SLOTS.size(),
                specializations.getOrDefault("science", List.of()), overflow);
        overflow.addAll(specializations.getOrDefault("martial_arts", List.of()));
        fillSlots(form, formFont, character, PLAY_INSTRUMENT_SLOTS, PLAY_INSTRUMENT_SLOTS.size(),
                specializations.getOrDefault("play_instrument", List.of()), overflow);
        return overflow;
    }

    private static int martialArtsLevel(CharacterData character, List<SkillRepository.SkillEntry> subs) {
        return subs.stream()
                .mapToInt(SkillRepository.SkillEntry::level)
                .min()
                .orElseGet(() -> character.skill("martial_arts"));
    }

    private static int fillSlots(
            PDAcroForm form,
            FormFont formFont,
            CharacterData character,
            List<SubskillSlot> slots,
            int maxPlaced,
            List<SkillRepository.SkillEntry> subs,
            List<SkillRepository.SkillEntry> overflow
    ) throws IOException {
        int placed = 0;
        for (SkillRepository.SkillEntry entry : subs) {
            SkillDefinition skill = entry.definition();
            String label = specializationLabel(skill);
            // AcroForm uses LiberationSans only; route unsupported glyphs (e.g. CJK, emoji) to the fallback page.
            if (placed < maxPlaced && canEncodeText(formFont.font(), pdfText(label))) {
                fillSubskillSlot(form, formFont.appearance(), character, slots.get(placed++),
                        label, skill.stat(), entry.level());
            } else {
                overflow.add(entry);
            }
        }
        return placed;
    }

    private static void fillSubskillSlot(
            PDAcroForm form,
            String appearance,
            CharacterData character,
            SubskillSlot slot,
            String label,
            String stat,
            int level
    ) throws IOException {
        fillText(form, appearance, slot.nameField(), label);
        fillText(form, appearance, slot.levelField(), level);
        fillText(form, appearance, slot.baseField(), character.stat(stat) + level);
    }

    private static String specializationLabel(SkillDefinition skill) {
        String id = skill.id();
        return id.substring(id.indexOf(':') + 1).strip();
    }

    private static boolean canEncodeText(PDType0Font font, String text) {
        for (int offset = 0; offset < text.length(); ) {
            int codePoint = text.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (!PdfFontChain.canEncode(font, new String(Character.toChars(codePoint)))) {
                return false;
            }
        }
        return true;
    }

    private static PdfFontChain appendSpecializations(
            PDDocument document, CharacterData character, List<SkillRepository.SkillEntry> extra, ResourceBundle messages
    ) throws IOException {
        if (extra.isEmpty()) {
            return null;
        }
        try (InputStream input = PDType0Font.class.getResourceAsStream(FONT_RESOURCE)) {
            if (input == null) {
                throw new IOException("PDF font is unavailable");
            }
            PDType0Font primaryFont = PDType0Font.load(document, input);
            PdfFontChain fontChain = new PdfFontChain(document, primaryFont);
            try {
                List<List<FontRun>> lines = new ArrayList<>();
                for (SkillRepository.SkillEntry entry : extra) {
                    SkillDefinition skill = entry.definition();
                    int level = entry.level();
                    String text = singleLinePdfText(
                            skill.name() + " — " + messages.getString("skills.specialization.pdf.level") + " "
                                    + level + ", " + messages.getString("skills.specialization.pdf.base") + " "
                                    + (character.stat(skill.stat()) + level)
                    );
                    lines.addAll(fontChain.wrap(text, 10, 490));
                }
                List<FontRun> titleRuns = fontChain.toRuns(
                        singleLinePdfText(messages.getString("skills.specialization.pdf.title"))
                );
                for (int start = 0; start < lines.size(); start += 44) {
                    PDPage page = new PDPage(PDRectangle.A4);
                    document.addPage(page);
                    try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                        content.beginText();
                        content.newLineAtOffset(50, 790);
                        writeRuns(content, titleRuns, 12);
                        for (int i = start; i < Math.min(start + 44, lines.size()); i++) {
                            content.newLineAtOffset(0, -16);
                            writeRuns(content, lines.get(i), 10);
                        }
                        content.endText();
                    }
                }
                return fontChain;
            } catch (IOException | RuntimeException e) {
                fontChain.close();
                throw e;
            }
        }
    }

    private static void writeRuns(PDPageContentStream content, List<FontRun> runs, float fontSize) throws IOException {
        for (FontRun run : runs) {
            content.setFont(run.font(), fontSize);
            content.showText(run.text());
        }
    }

    private record FontRun(PDType0Font font, String text) {
    }

    private static final class PdfFontChain implements AutoCloseable {
        private static final List<String> FALLBACK_FONT_PATHS = List.of(
                // Windows CJK fonts
                "C:\\Windows\\Fonts\\meiryo.ttc",
                "C:\\Windows\\Fonts\\YuGothR.ttc",
                "C:\\Windows\\Fonts\\msgothic.ttc",
                "C:\\Windows\\Fonts\\msyh.ttc",
                "C:\\Windows\\Fonts\\simsun.ttc",
                "C:\\Windows\\Fonts\\malgun.ttf",
                "C:\\Windows\\Fonts\\mingliub.ttc",
                "C:\\Windows\\Fonts\\NotoSansJP-VF.ttf",
                // macOS CJK fonts
                "/System/Library/Fonts/PingFang.ttc",
                "/System/Library/Fonts/Hiragino Sans GB.ttc",
                "/System/Library/Fonts/AppleSDGothicNeo.ttc",
                "/System/Library/Fonts/STHeiti Light.ttc",
                "/Library/Fonts/Arial Unicode.ttf",
                "/System/Library/Fonts/Supplemental/Arial Unicode.ttf",
                // Linux CJK fonts
                "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
                "/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc",
                "/usr/share/fonts/opentype/noto/NotoSansCJKjp-Regular.otf",
                "/usr/share/fonts/truetype/droid/DroidSansFallbackFull.ttf"
        );

        private final PDDocument document;
        private final PDType0Font primary;
        private final List<PDType0Font> fallbacks = new ArrayList<>();
        private final List<Closeable> resources = new ArrayList<>();
        private int nextFallbackIndex;

        private PdfFontChain(PDDocument document, PDType0Font primary) {
            this.document = document;
            this.primary = primary;
        }

        private List<List<FontRun>> wrap(String text, float fontSize, float maxWidth) throws IOException {
            List<List<FontRun>> lines = new ArrayList<>();
            List<FontRun> current = new ArrayList<>();
            float width = 0;
            for (int offset = 0; offset < text.length();) {
                int codePoint = text.codePointAt(offset);
                offset += Character.charCount(codePoint);
                ResolvedGlyph glyph = resolve(codePoint);
                float glyphWidth = glyph.font().getStringWidth(glyph.text()) * fontSize / 1000f;
                if (!current.isEmpty() && width + glyphWidth > maxWidth) {
                    lines.add(mergeRuns(current));
                    current.clear();
                    width = 0;
                }
                current.add(new FontRun(glyph.font(), glyph.text()));
                width += glyphWidth;
            }
            lines.add(mergeRuns(current));
            return lines;
        }

        private List<FontRun> toRuns(String text) {
            List<FontRun> raw = new ArrayList<>();
            for (int offset = 0; offset < text.length();) {
                int codePoint = text.codePointAt(offset);
                offset += Character.charCount(codePoint);
                ResolvedGlyph glyph = resolve(codePoint);
                raw.add(new FontRun(glyph.font(), glyph.text()));
            }
            return mergeRuns(raw);
        }

        private static List<FontRun> mergeRuns(List<FontRun> raw) {
            List<FontRun> merged = new ArrayList<>();
            for (FontRun run : raw) {
                if (!merged.isEmpty() && merged.getLast().font() == run.font()) {
                    FontRun previous = merged.removeLast();
                    merged.add(new FontRun(run.font(), previous.text() + run.text()));
                } else {
                    merged.add(run);
                }
            }
            return merged;
        }

        private ResolvedGlyph resolve(int codePoint) {
            String ch = new String(Character.toChars(codePoint));
            if (canEncode(primary, ch)) {
                return new ResolvedGlyph(primary, ch);
            }
            for (PDType0Font fallback : fallbacks) {
                if (canEncode(fallback, ch)) {
                    return new ResolvedGlyph(fallback, ch);
                }
            }
            while (nextFallbackIndex < FALLBACK_FONT_PATHS.size()) {
                PDType0Font loaded = loadNextFallback();
                if (loaded != null && canEncode(loaded, ch)) {
                    return new ResolvedGlyph(loaded, ch);
                }
            }
            return new ResolvedGlyph(primary, "?");
        }

        private static boolean canEncode(PDType0Font font, String ch) {
            try {
                return font.getStringWidth(ch) >= 0;
            } catch (IOException | IllegalArgumentException ignored) {
                return false;
            }
        }

        private PDType0Font loadNextFallback() {
            String candidate = FALLBACK_FONT_PATHS.get(nextFallbackIndex++);
            Path path = Path.of(candidate);
            if (!Files.isRegularFile(path)) {
                return null;
            }
            try {
                PDType0Font loaded;
                if (candidate.toLowerCase(Locale.ROOT).endsWith(".ttc")) {
                    TrueTypeCollection ttc = new TrueTypeCollection(path.toFile());
                    List<PDType0Font> first = new ArrayList<>(1);
                    try {
                        ttc.processAllFonts(ttf -> {
                            if (first.isEmpty() && isSubsettableTrueType(ttf)) {
                                first.add(PDType0Font.load(document, ttf, true));
                            }
                        });
                        if (first.isEmpty()) {
                            ttc.close();
                            return null;
                        }
                        resources.add(ttc);
                        loaded = first.getFirst();
                    } catch (IOException | RuntimeException e) {
                        ttc.close();
                        throw e;
                    }
                } else {
                    TrueTypeFont ttf = null;
                    try (RandomAccessReadBufferedFile reader = new RandomAccessReadBufferedFile(path.toFile())) {
                        ttf = new TTFParser().parse(reader);
                        if (!isSubsettableTrueType(ttf)) {
                            ttf.close();
                            return null;
                        }
                        loaded = PDType0Font.load(document, ttf, true);
                        resources.add(ttf);
                    } catch (IOException | RuntimeException e) {
                        if (ttf != null) {
                            ttf.close();
                        }
                        throw e;
                    }
                }
                fallbacks.add(loaded);
                return loaded;
            } catch (IOException | RuntimeException ignored) {
                // Skip unreadable or unsupported OS font files and continue searching fallbacks.
                return null;
            }
        }

        // CIDFontType2Embedder requires glyf/loca outlines and embedding/subsetting permission in OS/2 fsType.
        private static boolean isSubsettableTrueType(TrueTypeFont ttf) throws IOException {
            if (ttf instanceof OpenTypeFont otf && otf.isPostScript()) {
                return false;
            }
            Map<String, TTFTable> tables = ttf.getTableMap();
            if (!tables.containsKey("glyf") || !tables.containsKey("loca")) {
                return false;
            }
            OS2WindowsMetricsTable os2 = ttf.getOS2Windows();
            if (os2 == null) {
                return false;
            }
            int fsType = os2.getFsType();
            return (fsType & 0x000F) != 0x0002 && (fsType & 0x0300) == 0;
        }

        @Override
        public void close() throws IOException {
            IOException firstError = null;
            for (Closeable resource : resources) {
                try {
                    resource.close();
                } catch (IOException e) {
                    if (firstError == null) {
                        firstError = e;
                    }
                }
            }
            if (firstError != null) {
                throw firstError;
            }
        }

        private record ResolvedGlyph(PDType0Font font, String text) {
        }
    }

    private static void fillInventory(PDAcroForm form, String appearance, CharacterData character) throws IOException {
        List<OwnedItem> ammunition = character.getInventory().stream()
                .filter(item -> normalized(item.getCategory()).contains("боеприпас"))
                .toList();
        List<OwnedItem> equipment = character.getInventory().stream()
                .filter(item -> !normalized(item.getCategory()).contains("боеприпас"))
                .toList();

        fillText(form, appearance, "Боеприпасы", ammunition.stream()
                .map(item -> Objects.requireNonNullElse(item.getName(), "") + quantity(item))
                .toList());
        for (int index = 0; index < Math.min(18, equipment.size()); index++) {
            OwnedItem item = equipment.get(index);
            int row = index + 1;
            fillText(form, appearance, "Снаряжение_" + row, item.getName());
            fillText(form, appearance, "Заметки_снаряжение_" + row, inventoryDetails(item));
        }
    }

    private static void fillWeapons(PDAcroForm form, String appearance, CharacterData character) throws IOException {
        List<WeaponEntry> weapons = character.getWeapons();
        for (int index = 0; index < Math.min(3, weapons.size()); index++) {
            WeaponEntry weapon = weapons.get(index);
            int row = index + 1;
            fillText(form, appearance, "Оружие_" + row, weapon.getName());
            fillText(form, appearance, "Урон_оружие_" + row, weapon.getDamage());
            fillText(form, appearance, "Боепр_оружие_" + row, weapon.getMagazine());
            fillText(form, appearance, "СКОР_оружие_" + row, weapon.getRateOfFire());
            fillText(form, appearance, "Заметки_оружие_" + row, weapon.getSource());
        }

        for (int index = 0; index < Math.min(4, weapons.size()); index++) {
            WeaponEntry weapon = weapons.get(index);
            int row = index + 1;
            fillText(form, appearance, "Названия_оружия_" + row, weapon.getName());
            fillText(form, appearance, "Тип_оружия_" + row, weapon.getSource());
            fillText(form, appearance, "Навык_оружия_" + row, weapon.getSkill());
            fillText(form, appearance, "Основа_навыка_оружия_" + row, weaponBase(character, weapon));
            fillText(form, appearance, "Урон_оружия_" + row, weapon.getDamage());
            fillText(form, appearance, "Боепр_оружия_" + row, weapon.getMagazine());
            fillText(form, appearance, "СКОР_оружия_" + row, weapon.getRateOfFire());
        }
    }

    private static void fillCyberware(PDAcroForm form, String appearance, CharacterData character) throws IOException {
        Map<String, Deque<CyberwareSlot>> groups = cyberwareGroups();
        for (CyberwareEntry item : character.getCyberware()) {
            String category = item.getCategory();
            Deque<CyberwareSlot> slots = switch (category) {
                case "Стилевые импланты" -> groups.get("style");
                case "Нейроимплант" -> groups.get("neural");
                case "Система кибераудио" -> groups.get("audio");
                case "Киберглаз" -> groups.get("eyes");
                case "Киберрука" -> groups.get("arms");
                case "Кибернога" -> groups.get("legs");
                case "Киберрука/Кибернога" -> !groups.get("arms").isEmpty()
                        ? groups.get("arms") : groups.get("legs");
                case "Внутренние киберимпланты" -> groups.get("internal");
                case "Внешние киберимпланты" -> groups.get("external");
                case "Боргимплант", "Экзоскелет" -> groups.get("borg");
                default -> groups.get("external");
            };
            if (slots == null || slots.isEmpty()) {
                continue;
            }
            CyberwareSlot slot = slots.removeFirst();
            fillText(form, appearance, slot.nameField(), item.getName());
            fillText(form, appearance, slot.dataField(), cyberwareDetails(item));
            if (item.isInstalled() && slot.checkbox() != null) {
                check(form, slot.checkbox());
            }
        }
    }

    private static void embedAvatar(PDDocument document, PDAcroForm form, byte[] avatar) throws IOException {
        if (avatar == null || avatar.length == 0) {
            return;
        }
        PDField field = form.getField("Изображение1_af_image");
        if (field == null || field.getWidgets().isEmpty()) {
            throw new IOException("В PDF-шаблоне отсутствует поле аватара.");
        }
        PDAnnotationWidget widget = field.getWidgets().getFirst();
        PDPage page = widget.getPage();
        if (page == null) {
            page = findWidgetPage(document, widget);
        }
        if (page == null) {
            throw new IOException("В PDF-шаблоне не найдена страница аватара.");
        }

        PDRectangle rectangle = widget.getRectangle();
        PDImageXObject image = PDImageXObject.createFromByteArray(document, avatar, "avatar");
        float scale = Math.min(rectangle.getWidth() / image.getWidth(), rectangle.getHeight() / image.getHeight());
        float width = image.getWidth() * scale;
        float height = image.getHeight() * scale;
        float x = rectangle.getLowerLeftX() + (rectangle.getWidth() - width) / 2;
        float y = rectangle.getLowerLeftY() + (rectangle.getHeight() - height) / 2;

        widget.setHidden(true);
        try (PDPageContentStream stream = new PDPageContentStream(
                document, page, PDPageContentStream.AppendMode.APPEND, true, true
        )) {
            stream.saveGraphicsState();
            stream.addRect(rectangle.getLowerLeftX(), rectangle.getLowerLeftY(),
                    rectangle.getWidth(), rectangle.getHeight());
            stream.clip();
            stream.drawImage(image, x, y, width, height);
            stream.restoreGraphicsState();
        }
    }

    private static PDPage findWidgetPage(PDDocument document, PDAnnotationWidget widget) throws IOException {
        for (PDPage page : document.getPages()) {
            if (page.getAnnotations().stream()
                    .anyMatch(annotation -> annotation.getCOSObject() == widget.getCOSObject())) {
                return page;
            }
        }
        return null;
    }

    private static void fillText(PDAcroForm form, String appearance, String name, int value) throws IOException {
        fillText(form, appearance, name, Integer.toString(value));
    }

    private static void fillText(PDAcroForm form, String appearance, String name, List<String> values) throws IOException {
        fillText(form, appearance, name, values, ", ");
    }

    private static void fillText(
            PDAcroForm form, String appearance, String name, List<String> values, String separator
    ) throws IOException {
        fillText(form, appearance, name, String.join(separator, values));
    }

    private static void fillText(PDAcroForm form, String appearance, String name, String value) throws IOException {
        PDField field = form.getField(name);
        if (!(field instanceof PDTextField textField)) {
            throw new IOException("В PDF-шаблоне отсутствует текстовое поле «" + name + "».");
        }
        textField.setDefaultAppearance(appearance);
        textField.setValue(pdfText(value));
    }

    private static void check(PDAcroForm form, String name) throws IOException {
        PDField field = form.getField(name);
        if (!(field instanceof PDCheckBox checkBox)) {
            throw new IOException("В PDF-шаблоне отсутствует флажок «" + name + "».");
        }
        checkBox.check();
    }

    private static String weaponBase(CharacterData character, WeaponEntry weapon) {
        return SkillRepository.all().stream()
                .filter(skill -> skill.name().equals(weapon.getSkill()))
                .findFirst()
                .map(skill -> {
                    int level = skill.id().equals("martial_arts")
                            ? martialArtsLevel(character, SkillRepository.forCharacter(character.getSkills()).stream()
                                    .filter(entry -> "martial_arts".equals(SkillRepository.parentIdOf(entry.definition()))
                                            && SkillRepository.isSpecialization(entry.definition()))
                                    .toList())
                            : SkillRepository.effectiveSkillLevel(character.getSkills(), skill.id());
                    return Integer.toString(character.stat(skill.stat()) + level);
                })
                .orElse("");
    }

    private static String inventoryDetails(OwnedItem item) {
        var values = new ArrayList<String>();
        if (item.getQuantity() > 1) values.add("x" + item.getQuantity());
        if (item.isEquipped()) values.add("экипировано");
        if (item.getCategory() != null && !item.getCategory().isBlank()) values.add(item.getCategory());
        if (item.getPrice() > 0) values.add(money(item.getPrice()));
        if (item.getSource() != null && !item.getSource().isBlank()) values.add(item.getSource());
        String notes = plainText(item.getNotes());
        if (!notes.isBlank()) values.add(notes);
        return String.join(" · ", values);
    }

    private static String cyberwareDetails(CyberwareEntry item) {
        var values = new ArrayList<String>();
        values.add(item.isInstalled() ? "уст." : "не уст.");
        values.add("ПЧ " + item.getHumanityLoss());
        if (item.getPrice() > 0) values.add(money(item.getPrice()));
        if (item.getSource() != null && !item.getSource().isBlank()) values.add(item.getSource());
        return String.join(" · ", values);
    }

    private static String quantity(OwnedItem item) {
        return item.getQuantity() > 1 ? " x" + item.getQuantity() : "";
    }

    private static String money(int value) {
        return String.format(Locale.ROOT, "%,d eb", value).replace(',', ' ');
    }

    private static String normalized(String value) {
        return value == null ? "" : value.toLowerCase(Locale.forLanguageTag("ru")).strip();
    }

    static String plainText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        String text = HTML_HIDDEN.matcher(html).replaceAll("");
        text = HTML_BREAK.matcher(text).replaceAll("\n");
        text = HTML_TAG.matcher(text).replaceAll("");
        text = decodeNumericEntities(text)
                .replace("&nbsp;", " ")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&");
        return text.replace('\u00a0', ' ')
                .replaceAll("[ \\t]+\\n", "\n")
                .replaceAll("\\n[ \\t]+", "\n")
                .replaceAll("\\n{3,}", "\n\n")
                .strip();
    }

    private static String decodeNumericEntities(String value) {
        Matcher matcher = NUMERIC_ENTITY.matcher(value);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String encoded = matcher.group(1);
            int radix = encoded.startsWith("x") || encoded.startsWith("X") ? 16 : 10;
            String digits = radix == 16 ? encoded.substring(1) : encoded;
            try {
                matcher.appendReplacement(result, Matcher.quoteReplacement(
                        Character.toString(Integer.parseInt(digits, radix))
                ));
            } catch (IllegalArgumentException error) {
                matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group()));
            }
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private static String singleLinePdfText(String value) {
        return pdfText(value).replace('\n', ' ');
    }

    private static String pdfText(String value) {
        if (value == null) {
            return "";
        }
        String normalized = value
                .replace('\u2010', '-')
                .replace('\u2011', '-')
                .replace('\u2012', '-')
                .replace('\u2013', '-')
                .replace('\u2014', '-')
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .replace('\t', ' ');
        var result = new StringBuilder(normalized.length());
        normalized.codePoints()
                .filter(codePoint -> codePoint == '\n' || !Character.isISOControl(codePoint))
                .forEach(result::appendCodePoint);
        return result.toString();
    }

    private static Map<String, PdfSkillFields> skillFields() {
        Map<String, PdfSkillFields> fields = new LinkedHashMap<>();
        addSkill(fields, "concentration", "Концентрация", "ОСН_Концентрация");
        addSkill(fields, "conceal", "Скрытие_обнаружение_объекта", "ОСН_Скрытие_обнаружение_объекта");
        addSkill(fields, "lip_reading", "Чтение_по_губам", "ОСН_Чтение_по_губам");
        addSkill(fields, "perception", "Восприятие", "ОСН_Восприятие");
        addSkill(fields, "tracking", "Выслеживание", "ОСН_Выслеживание");
        addSkill(fields, "athletics", "Атлетика", "ОСН_Акробатика");
        addSkill(fields, "contortionist", "Акробатика", "ОСН_акробатика");
        addSkill(fields, "dance", "Танец", "ОСН_Танец");
        addSkill(fields, "endurance", "Выносливость", "ОСН_Выносливость");
        addSkill(fields, "resist", "Сопротивление_пыткам_наркотикам", "ОСН_Сопротивление_пыткам_наркотикам");
        addSkill(fields, "stealth", "Скрытность", "ОСН_Скрытность");
        addSkill(fields, "drive_land", "Вождение", "ОСН_Вождение");
        addSkill(fields, "pilot_air", "Пилотирование", "ОСН_Пилотирование");
        addSkill(fields, "pilot_sea", "Судовождение", "ОСН_Судовождение");
        addSkill(fields, "riding", "Верховая_езда", "ОСН_Верховая_езда");
        addSkill(fields, "accounting", "Бухгалтерия", "ОСН_Бухгалтерия");
        addSkill(fields, "animal_handling", "Обращение_с_животными", "ОСН_Обращение с животными");
        addSkill(fields, "bureaucracy", "Бюрократия", "ОСН_Бюрократия");
        addSkill(fields, "business", "Бизнес", "ОСН_Бизнес");
        addSkill(fields, "composition", "Композиция", "ОСН_Композиция");
        addSkill(fields, "criminology", "Криминология", "ОСН_Криминология");
        addSkill(fields, "cryptography", "Криптография", "ОСН_Криптография");
        addSkill(fields, "deduction", "Дедукция", "ОСН_Дедукция");
        addSkill(fields, "education", "Образование", "ОСН_Образование");
        addSkill(fields, "gambling", "Азартные_игры", "ОСН_Азартные_игры");
        addSkill(fields, "language", "Язык_1", "ОСН_Язык_1");
        addSkill(fields, "library_search", "Поиск_информации", "ОСН_Поиск_информации");
        addSkill(fields, "local_expert", "Знание_района_1", "ОСН_Знание_района_1");
        addSkill(fields, "science", "Наука_1", "ОСН_Наука_1");
        addSkill(fields, "tactics", "Тактика", "ОСН_Тактика");
        addSkill(fields, "wilderness", "Выживание_в_дикой_местности", "ОСН_Выживание_в_дикой_местности");
        addSkill(fields, "brawling", "Драка", "ОСН_Драка");
        addSkill(fields, "evasion", "Уклонение", "ОСН_Уклонение");
        addSkill(fields, "martial_arts", "Боевые_искусства", "ОСН_Боевые_искусства");
        addSkill(fields, "melee", "Холодное оружие", "ОСН_Холодное_оружие");
        addSkill(fields, "acting", "Актёрское_мастерство", "ОСН_Актёрское_мастерство");
        addSkill(fields, "bribery", "Взяточничество", "ОСН_Взяточничество");
        addSkill(fields, "conversation", "Общение", "ОСН_Общение");
        addSkill(fields, "human_perception", "Проницательность", "ОСН_Проницательность");
        addSkill(fields, "interrogation", "Допрос", "ОСН_Допрос");
        addSkill(fields, "persuasion", "Убеждение", "ОСН_Убеждение");
        addSkill(fields, "personal_grooming", "Уход_за_собой", "ОСН_Уход_за_собой");
        addSkill(fields, "streetwise", "Опыт_на_улицах", "ОСН_Опыт_на_улицах");
        addSkill(fields, "trading", "Торговля", "ОСН_Торговля");
        addSkill(fields, "wardrobe", "Гардероб_и_стиль", "ОСН_Гардероб_и_стиль");
        addSkill(fields, "air_tech", "Авиатехника", "ОСН_Авиатехника");
        addSkill(fields, "basic_tech", "Основы техники", "ОСН_Основы_техники");
        addSkill(fields, "cybertech", "Кибертехника", "ОСН_Кибертехника");
        addSkill(fields, "demolitions", "Взрывотехника", "ОСН_Взрывотехника");
        addSkill(fields, "electronics", "Электроника_безопасность", "ОСН_Электроника_безопасность");
        addSkill(fields, "first_aid", "Первая_помощь", "ОСН_Первая_помощь");
        addSkill(fields, "forgery", "Фальсификация", "ОСН_Фальсификация");
        addSkill(fields, "land_tech", "Автомеханика", "ОСН_Автомеханика");
        addSkill(fields, "paint", "Живопись_рисование_скульптура", "ОСН_Живопись_рисование_скульптура");
        addSkill(fields, "paramedic", "Парамедицина", "ОСН_Парамедицина");
        addSkill(fields, "photo", "Фотография_видео", "ОСН_Фотография_видео");
        addSkill(fields, "pick_lock", "Взлом_замков", "ОСН_Взлом_замков");
        addSkill(fields, "pick_pocket", "Карманная_кража", "ОСН_Карманная_кража");
        addSkill(fields, "sea_tech", "Судоремонт", "ОСН_Судоремонт");
        addSkill(fields, "weaponstech", "Оружейная техника", "ОСН_Оружейная_техника");
        addSkill(fields, "archery", "Луки_и_арбалеты", "ОСН_Луки_и_арбалеты");
        addSkill(fields, "autofire", "Автоогонь", "ОСН_Автоогонь");
        addSkill(fields, "handgun", "Короткоствольное_оружие", "ОСН_Короткоствольное_оружие");
        addSkill(fields, "heavy_weapons", "Тяжёлое_оружие", "ОСН_Тяжёлое_оружие");
        addSkill(fields, "shoulder_arms", "Длинноствольное_оружие", "ОСН_Длинноствольное_оружие");
        addSkill(fields, "play_instrument", "Игра_на_инструменте_1", "ОСН_Игра_на_инструменте_1");
        return Map.copyOf(fields);
    }

    private static void addSkill(Map<String, PdfSkillFields> fields, String id, String level, String base) {
        fields.put(id, new PdfSkillFields(level, base));
    }

    private static Map<String, Deque<CyberwareSlot>> cyberwareGroups() {
        Map<String, Deque<CyberwareSlot>> groups = new LinkedHashMap<>();
        groups.put("audio", slots("Опция_кибераудио", "Данные_опция_кибераудио", 3, "Флажок 15"));
        groups.put("eyes", combinedSlots(List.of(
                slotSeries("Опция_правый_глаз", "Данные_опция_правый_глаз", 3, "Флажок 14"),
                slotSeries("Опция_левый_глаз", "Данные_опция_левый_глаз", 3, "Флажок 16")
        )));
        groups.put("arms", combinedSlots(List.of(
                slotSeries("Опция_правая_рука", "Данные_опция_правая_рука", 4, "Флажок 13"),
                slotSeries("Опция_левая_рука", "Данные_опция_левая_рука", 4, "Флажок 9")
        )));
        groups.put("legs", combinedSlots(List.of(
                slotSeries("Опция_правая_нога", "Данные_опция_правая_нога", 3, "Флажок 12"),
                slotSeries("Опция_левая_нога", "Данные_опция_левая_нога", 3, "Флажок 10")
        )));
        groups.put("neural", slots("Опция_нейролинк", "Данные_опция_нейролинк", 5, "Флажок 11"));
        groups.put("internal", slots("Внутренние_импланты", "Данные_внутренние_импланты", 7, null));
        groups.put("external", slots("Внешние_импланты", "Данные_внешние_импланты", 7, null));
        groups.put("style", slots("Стилевые_киберимпланты", "Данные_стилевые_киберимпланты", 7, null));
        groups.put("borg", slots("Боргирование", "Данные_боргирование", 7, null));
        return groups;
    }

    private static Deque<CyberwareSlot> slots(
            String namePrefix, String dataPrefix, int count, String checkbox
    ) {
        return new ArrayDeque<>(slotSeries(namePrefix, dataPrefix, count, checkbox));
    }

    private static List<CyberwareSlot> slotSeries(
            String namePrefix, String dataPrefix, int count, String checkbox
    ) {
        List<CyberwareSlot> slots = new ArrayList<>();
        for (int index = 1; index <= count; index++) {
            slots.add(new CyberwareSlot(namePrefix + "_" + index, dataPrefix + "_" + index, checkbox));
        }
        return slots;
    }

    private static Deque<CyberwareSlot> combinedSlots(List<List<CyberwareSlot>> lists) {
        Deque<CyberwareSlot> result = new ArrayDeque<>();
        lists.forEach(result::addAll);
        return result;
    }

    public Path export(CharacterData character, Path destination) throws IOException {
        return export(character, destination, ResourceBundle.getBundle("io.github.spechurkin.red_companion.messages"));
    }

    public Path export(CharacterData character, Path destination, ResourceBundle messages) throws IOException {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(messages, "messages");
        Path parent = destination.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        byte[] template;
        try (InputStream input = PdfExportService.class.getResourceAsStream(TEMPLATE_RESOURCE)) {
            if (input == null) {
                throw new IOException("PDF-шаблон не найден в приложении.");
            }
            template = input.readAllBytes();
        }

        try (PDDocument document = Loader.loadPDF(template)) {
            PDAcroForm form = document.getDocumentCatalog().getAcroForm();
            if (form == null) {
                throw new IOException("PDF-шаблон не содержит заполняемую форму.");
            }
            FormFont formFont = installUnicodeFont(document, form);
            String appearance = formFont.appearance();
            form.setNeedAppearances(false);

            fillIdentity(form, appearance, character);
            fillStats(form, appearance, character);
            List<SkillRepository.SkillEntry> overflowSpecializations = fillSkills(form, formFont, character);
            fillInventory(form, appearance, character);
            fillWeapons(form, appearance, character);
            fillCyberware(form, appearance, character);
            embedAvatar(document, form, character.getAvatarImage());
            // Keep fallback font streams open until save() finishes subsetting embedded fonts.
            try (PdfFontChain fontChain = appendSpecializations(document, character, overflowSpecializations, messages);
                 var output = Files.newOutputStream(destination)) {
                document.save(output);
            }
        }
        return destination;
    }

    private record FormFont(PDType0Font font, String appearance) {
    }

    private record SubskillSlot(String nameField, String levelField, String baseField) {
    }

    private record PdfSkillFields(String level, String base) {
    }

    private record CyberwareSlot(String nameField, String dataField, String checkbox) {
    }
}
