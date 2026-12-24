package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.SkillDefinition;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class SkillRepository {
    private static final Locale RU = Locale.forLanguageTag("ru");
    private static final Set<String> SPECIALIZABLE_IDS = Set.of(
            "language", "local_expert", "science", "martial_arts", "play_instrument"
    );
    private static final Map<String, String> DEFAULT_SPECIALIZATION_LABELS = createDefaultSpecializationLabels();
    private static final Map<String, String> DEFAULT_SPECIALIZATION_IDS = createDefaultSpecializationIds();
    private static final Set<String> DEFAULT_SPECIALIZATION_ID_SET = Set.copyOf(DEFAULT_SPECIALIZATION_IDS.values());
    private static final Map<String, SkillDefinition> BASE_BY_ID = indexBaseSkills();

    private SkillRepository() {
    }

    public static List<SkillDefinition> specializable() {
        return all().stream()
                .filter(SkillRepository::isSpecializableParent)
                .toList();
    }

    public static List<SkillDefinition> defaultSpecializations() {
        var result = new ArrayList<SkillDefinition>(DEFAULT_SPECIALIZATION_LABELS.size());
        DEFAULT_SPECIALIZATION_LABELS.forEach((parentId, label) ->
                result.add(specialization(BASE_BY_ID.get(parentId), label))
        );
        return List.copyOf(result);
    }

    public static Map<String, Integer> startingSkills() {
        var result = new LinkedHashMap<String, Integer>();
        for (SkillDefinition definition : all()) {
            if (definition.basic()) {
                result.put(definition.id(), 2);
            }
        }
        for (SkillDefinition definition : defaultSpecializations()) {
            result.put(definition.id(), 2);
        }
        return result;
    }

    public static SkillDefinition specialization(String skillId, String name) {
        SkillDefinition parent = BASE_BY_ID.get(skillId);
        if (parent == null || !isSpecializableParentId(skillId)) {
            throw new IllegalArgumentException("Unknown skill: " + skillId);
        }
        return specialization(parent, name);
    }

    public static SkillDefinition specialization(SkillDefinition parent, String label) {
        if (parent == null || !isSpecializableParent(parent)) {
            throw new IllegalArgumentException("Unknown skill: " + (parent == null ? null : parent.id()));
        }
        String cleanLabel = label == null ? "" : label.strip();
        if (!validSpecializationName(cleanLabel)) {
            throw new IllegalArgumentException("Invalid specialization name");
        }
        String id = parent.id() + ":" + cleanLabel;
        return new SkillDefinition(
                id,
                parent.name() + " (" + cleanLabel + ")",
                parent.group(),
                parent.stat(),
                parent.multiplier(),
                DEFAULT_SPECIALIZATION_ID_SET.contains(id)
        );
    }

    public static List<SkillEntry> forCharacter(Map<String, Integer> storedSkills) {
        Map<String, Integer> safeStored = storedSkills == null ? Map.of() : storedSkills;
        var seenIds = new LinkedHashSet<String>();
        var children = new LinkedHashMap<String, List<SkillEntry>>();

        for (SkillDefinition defaultSpec : defaultSpecializations()) {
            int level = resolveDefaultSpecializationLevel(safeStored, defaultSpec);
            children.computeIfAbsent(parentIdOf(defaultSpec), ignored -> new ArrayList<>())
                    .add(new SkillEntry(defaultSpec, level));
            seenIds.add(normalizeKey(defaultSpec.id()));
        }

        for (Map.Entry<String, Integer> entry : safeStored.entrySet()) {
            String id = entry.getKey();
            if (!isManagedSpecializationId(id)) {
                continue;
            }
            int separator = id.indexOf(':');
            String parentId = id.substring(0, separator);
            String label = id.substring(separator + 1).strip();
            SkillDefinition parent = BASE_BY_ID.get(parentId);
            String normalizedId = normalizeKey(parentId + ":" + label);
            if (!seenIds.add(normalizedId)) {
                continue;
            }
            int level = entry.getValue() == null ? 0 : entry.getValue();
            children.computeIfAbsent(parentId, ignored -> new ArrayList<>())
                    .add(new SkillEntry(specialization(parent, label), level));
        }

        var result = new ArrayList<SkillEntry>();
        for (SkillDefinition parent : all()) {
            Integer storedLevel = isSpecializableParent(parent) ? Integer.valueOf(0) : safeStored.get(parent.id());
            int level = storedLevel == null ? 0 : storedLevel;
            result.add(new SkillEntry(parent, level));
            result.addAll(children.getOrDefault(parent.id(), List.of()));
        }
        return List.copyOf(result);
    }

    public static int effectiveSkillLevel(Map<String, Integer> storedSkills, String id) {
        if (storedSkills == null || id == null) {
            return 0;
        }
        String defaultId = DEFAULT_SPECIALIZATION_IDS.get(id);
        if (defaultId != null) {
            Integer level = findStoredValue(storedSkills, defaultId);
            if (level != null) {
                return level;
            }
        }
        Integer direct = storedSkills.get(id);
        return direct == null ? 0 : direct;
    }

    public static Comparator<SkillDefinition> nameComparator(Collator collator, boolean descendingTableSort) {
        Objects.requireNonNull(collator, "collator");
        return (left, right) -> {
            if (left == right) {
                return 0;
            }
            if (left == null) {
                return descendingTableSort ? -1 : 1;
            }
            if (right == null) {
                return descendingTableSort ? 1 : -1;
            }
            SkillDefinition leftParent = parentOf(left);
            SkillDefinition rightParent = parentOf(right);
            int family = collator.compare(leftParent.name(), rightParent.name());
            if (family != 0) {
                return family;
            }
            family = leftParent.id().compareTo(rightParent.id());
            if (family != 0) {
                return family;
            }
            boolean leftSpecialization = isSpecialization(left);
            boolean rightSpecialization = isSpecialization(right);
            if (leftSpecialization != rightSpecialization) {
                int parentFirst = leftSpecialization ? 1 : -1;
                // TableView reverses the comparator for descending sort.
                return descendingTableSort ? -parentFirst : parentFirst;
            }
            return collator.compare(left.name(), right.name());
        };
    }

    public static boolean isSpecializableParent(SkillDefinition definition) {
        return definition != null && isSpecializableParentId(definition.id());
    }

    public static boolean isSpecializableParentId(String id) {
        return id != null && SPECIALIZABLE_IDS.contains(id);
    }

    public static boolean isSpecialization(SkillDefinition definition) {
        return definition != null && isSpecializationId(definition.id());
    }

    public static boolean isSpecializationId(String id) {
        return id != null && id.contains(":");
    }

    public static boolean isManagedSpecializationId(String id) {
        if (!isSpecializationId(id)) {
            return false;
        }
        int separator = id.indexOf(':');
        if (separator <= 0) {
            return false;
        }
        String parentId = id.substring(0, separator);
        String label = id.substring(separator + 1).strip();
        return BASE_BY_ID.containsKey(parentId)
                && isSpecializableParentId(parentId)
                && validSpecializationName(label);
    }

    public static boolean isDefaultSpecialization(SkillDefinition definition) {
        return definition != null && DEFAULT_SPECIALIZATION_ID_SET.contains(definition.id());
    }

    public static boolean isRemovableSpecialization(SkillDefinition definition) {
        return isSpecialization(definition) && !isDefaultSpecialization(definition);
    }

    public static boolean isLegacyMigratedParentId(String id) {
        return id != null && DEFAULT_SPECIALIZATION_IDS.containsKey(id);
    }

    public static String parentIdOf(SkillDefinition definition) {
        if (definition == null) {
            return "";
        }
        String id = definition.id();
        int separator = id.indexOf(':');
        return separator >= 0 ? id.substring(0, separator) : id;
    }

    public static SkillDefinition parentOf(SkillDefinition definition) {
        if (definition == null) {
            return null;
        }
        return BASE_BY_ID.getOrDefault(parentIdOf(definition), definition);
    }

    private static int resolveDefaultSpecializationLevel(
            Map<String, Integer> storedSkills,
            SkillDefinition defaultSpec
    ) {
        Integer explicit = findStoredValue(storedSkills, defaultSpec.id());
        if (explicit != null) {
            return explicit;
        }
        // Migrate legacy parent entries ("language", "local_expert") that used to hold these defaults.
        Integer legacy = storedSkills.get(parentIdOf(defaultSpec));
        return legacy == null ? 0 : legacy;
    }

    private static Integer findStoredValue(Map<String, Integer> storedSkills, String canonicalId) {
        if (storedSkills.containsKey(canonicalId)) {
            Integer exact = storedSkills.get(canonicalId);
            return exact == null ? 0 : exact;
        }
        String target = normalizeKey(canonicalId);
        for (Map.Entry<String, Integer> entry : storedSkills.entrySet()) {
            if (entry.getKey() != null && normalizeKey(entry.getKey()).equals(target)) {
                return entry.getValue() == null ? 0 : entry.getValue();
            }
        }
        return null;
    }

    private static String normalizeKey(String id) {
        int separator = id.indexOf(':');
        if (separator < 0) {
            return id.toLowerCase(RU).strip();
        }
        String parent = id.substring(0, separator);
        String label = id.substring(separator + 1).toLowerCase(RU).strip();
        return parent + ":" + label;
    }

    private static boolean validSpecializationName(String name) {
        return !name.isEmpty() && name.length() <= 80 && name.codePoints().noneMatch(Character::isISOControl);
    }

    private static Map<String, String> createDefaultSpecializationLabels() {
        var labels = new LinkedHashMap<String, String>();
        labels.put("language", "Уличный сленг");
        labels.put("local_expert", "Твой дом");
        return Map.copyOf(labels);
    }

    private static Map<String, String> createDefaultSpecializationIds() {
        var ids = new LinkedHashMap<String, String>();
        DEFAULT_SPECIALIZATION_LABELS.forEach((parentId, label) -> ids.put(parentId, parentId + ":" + label));
        return Map.copyOf(ids);
    }

    private static Map<String, SkillDefinition> indexBaseSkills() {
        var byId = new LinkedHashMap<String, SkillDefinition>();
        for (SkillDefinition definition : all()) {
            byId.put(definition.id(), definition);
        }
        return Map.copyOf(byId);
    }

    public static List<SkillDefinition> all() {
        return List.of(
                skill("concentration", "Концентрация", "Навыки восприятия", "ВОЛ", 1, true),
                skill("conceal", "Скрытие/обнаружение объекта", "Навыки восприятия", "ИНТ", 1, false),
                skill("lip_reading", "Чтение по губам", "Навыки восприятия", "ИНТ", 1, false),
                skill("perception", "Восприятие", "Навыки восприятия", "ИНТ", 1, true),
                skill("tracking", "Выслеживание", "Навыки восприятия", "ИНТ", 1, false),

                skill("athletics", "Атлетика", "Физические навыки", "ЛВК", 1, true),
                skill("contortionist", "Акробатика", "Физические навыки", "ЛВК", 1, false),
                skill("dance", "Танец", "Физические навыки", "ЛВК", 1, false),
                skill("endurance", "Выносливость", "Физические навыки", "ВОЛ", 1, false),
                skill("resist", "Сопротивление пыткам/наркотикам", "Физические навыки", "ВОЛ", 1, false),
                skill("stealth", "Скрытность", "Физические навыки", "ЛВК", 1, true),

                skill("drive_land", "Вождение", "Навыки управления", "РЕА", 1, false),
                skill("pilot_air", "Пилотирование", "Навыки управления", "РЕА", 2, false),
                skill("pilot_sea", "Судовождение", "Навыки управления", "РЕА", 1, false),
                skill("riding", "Верховая езда", "Навыки управления", "РЕА", 1, false),

                skill("accounting", "Бухгалтерия", "Навыки образования", "ИНТ", 1, false),
                skill("animal_handling", "Обращение с животными", "Навыки образования", "ИНТ", 1, false),
                skill("bureaucracy", "Бюрократия", "Навыки образования", "ИНТ", 1, false),
                skill("business", "Бизнес", "Навыки образования", "ИНТ", 1, false),
                skill("composition", "Композиция", "Навыки образования", "ИНТ", 1, false),
                skill("criminology", "Криминология", "Навыки образования", "ИНТ", 1, false),
                skill("cryptography", "Криптография", "Навыки образования", "ИНТ", 1, false),
                skill("deduction", "Дедукция", "Навыки образования", "ИНТ", 1, false),
                skill("education", "Образование", "Навыки образования", "ИНТ", 1, true),
                skill("gambling", "Азартные игры", "Навыки образования", "ИНТ", 1, false),
                skill("language", "Язык", "Навыки образования", "ИНТ", 1, false),
                skill("library_search", "Поиск информации", "Навыки образования", "ИНТ", 1, false),
                skill("local_expert", "Знание района", "Навыки образования", "ИНТ", 1, false),
                skill("science", "Наука", "Навыки образования", "ИНТ", 1, false),
                skill("tactics", "Тактика", "Навыки образования", "ИНТ", 1, false),
                skill("wilderness", "Выживание в дикой местности", "Навыки образования", "ИНТ", 1, false),

                skill("brawling", "Драка", "Навыки рукопашного боя", "ЛВК", 1, true),
                skill("evasion", "Уклонение", "Навыки рукопашного боя", "ЛВК", 1, true),
                skill("martial_arts", "Боевые искусства", "Навыки рукопашного боя", "ЛВК", 2, false),
                skill("melee", "Холодное оружие", "Навыки рукопашного боя", "ЛВК", 1, false),

                skill("acting", "Актёрское мастерство", "Творческие навыки", "ХАР", 1, false),
                skill("wardrobe", "Гардероб и стиль", "Социальные навыки", "ХАР", 1, false),
                skill("bribery", "Взяточничество", "Социальные навыки", "ХАР", 1, false),
                skill("conversation", "Общение", "Социальные навыки", "ЭМП", 1, true),
                skill("human_perception", "Проницательность", "Социальные навыки", "ЭМП", 1, true),
                skill("interrogation", "Допрос", "Социальные навыки", "ХАР", 1, false),
                skill("persuasion", "Убеждение", "Социальные навыки", "ХАР", 1, true),
                skill("personal_grooming", "Уход за собой", "Социальные навыки", "ХАР", 1, false),
                skill("streetwise", "Опыт на улицах", "Социальные навыки", "ХАР", 1, false),
                skill("trading", "Торговля", "Социальные навыки", "ХАР", 1, false),

                skill("air_tech", "Авиатехника", "Технические навыки", "ТЕХ", 1, false),
                skill("basic_tech", "Основы техники", "Технические навыки", "ТЕХ", 1, false),
                skill("cybertech", "Кибертехника", "Технические навыки", "ТЕХ", 1, false),
                skill("demolitions", "Взрывотехника", "Технические навыки", "ТЕХ", 2, false),
                skill("electronics", "Электроника/безопасность", "Технические навыки", "ТЕХ", 2, false),
                skill("first_aid", "Первая помощь", "Технические навыки", "ТЕХ", 1, true),
                skill("forgery", "Фальсификация", "Технические навыки", "ТЕХ", 1, false),
                skill("land_tech", "Автомеханика", "Технические навыки", "ТЕХ", 1, false),
                skill("paint", "Живопись/рисование/скульптура", "Технические навыки", "ТЕХ", 1, false),
                skill("paramedic", "Парамедицина", "Технические навыки", "ТЕХ", 2, false),
                skill("photo", "Фотография/видео", "Технические навыки", "ТЕХ", 1, false),
                skill("pick_lock", "Взлом замков", "Технические навыки", "ТЕХ", 1, false),
                skill("pick_pocket", "Карманная кража", "Технические навыки", "ТЕХ", 1, false),
                skill("sea_tech", "Судоремонт", "Технические навыки", "ТЕХ", 1, false),
                skill("weaponstech", "Оружейная техника", "Технические навыки", "ТЕХ", 1, false),

                skill("archery", "Луки и арбалеты", "Навыки боя на дистанции", "РЕА", 1, false),
                skill("autofire", "Автоогонь", "Навыки боя на дистанции", "РЕА", 2, false),
                skill("handgun", "Короткоствольное оружие", "Навыки боя на дистанции", "РЕА", 1, false),
                skill("heavy_weapons", "Тяжёлое оружие", "Навыки боя на дистанции", "РЕА", 2, false),
                skill("shoulder_arms", "Длинноствольное оружие", "Навыки боя на дистанции", "РЕА", 1, false),

                skill("play_instrument", "Игра на инструменте", "Творческие навыки", "ТЕХ", 1, false)
        );
    }

    private static SkillDefinition skill(
            String id, String name, String group, String stat, int multiplier, boolean basic
    ) {
        return new SkillDefinition(id, name, group, stat, multiplier, basic);
    }

    public record SkillEntry(SkillDefinition definition, int level) {
    }
}
