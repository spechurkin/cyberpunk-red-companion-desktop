package com.svyat.red_companion.service;

import com.svyat.red_companion.model.SkillDefinition;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class SkillRepository {
    private static final Set<String> SPECIALIZABLE = Set.of(
            "language", "local_expert", "science", "martial_arts", "play_instrument"
    );
    private SkillRepository() {
    }

    public static List<SkillDefinition> specializable() {
        return all().stream().filter(skill -> SPECIALIZABLE.contains(skill.id())).toList();
    }

    public static SkillDefinition specialization(String skillId, String name) {
        SkillDefinition parent = specializable().stream()
                .filter(skill -> skill.id().equals(skillId))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown skill: " + skillId));
        String label = name == null ? "" : name.strip();
        if (!validSpecializationName(label)) {
            throw new IllegalArgumentException("Invalid specialization name");
        }
        String parentName = parent.name().replaceFirst(" \\([^)]*\\)$", "");
        return new SkillDefinition(parent.id() + ":" + label, parentName + " (" + label + ")",
                parent.group(), parent.stat(), parent.multiplier(), false);
    }

    public static List<SkillDefinition> forCharacter(Map<String, Integer> levels) {
        Map<String, List<SkillDefinition>> extra = new LinkedHashMap<>();
        for (String id : levels.keySet()) {
            if (id == null) {
                continue;
            }
            int separator = id.indexOf(':');
            if (separator <= 0 || !SPECIALIZABLE.contains(id.substring(0, separator))) {
                continue;
            }
            String name = id.substring(separator + 1).strip();
            if (!validSpecializationName(name)) {
                continue;
            }
            String parentId = id.substring(0, separator);
            SkillDefinition skill = specialization(parentId, name);
            extra.computeIfAbsent(parentId, ignored -> new ArrayList<>()).add(new SkillDefinition(
                    id, skill.name(), skill.group(), skill.stat(), skill.multiplier(), false));
        }
        var result = new ArrayList<SkillDefinition>();
        for (SkillDefinition parent : all()) {
            result.add(parent);
            result.addAll(extra.getOrDefault(parent.id(), List.of()));
        }
        return List.copyOf(result);
    }

    public static Comparator<SkillDefinition> nameComparator(Collator collator, boolean descendingTableSort) {
        Map<String, String> parents = specializable().stream()
                .collect(Collectors.toMap(SkillDefinition::id, SkillDefinition::name));
        return (left, right) -> {
            String leftId = familyId(left.id());
            String rightId = familyId(right.id());
            int family = collator.compare(parents.getOrDefault(leftId, left.name()),
                    parents.getOrDefault(rightId, right.name()));
            if (family != 0) {
                return family;
            }
            family = leftId.compareTo(rightId);
            if (family != 0) {
                return family;
            }
            boolean leftSpecialization = !left.id().equals(leftId);
            boolean rightSpecialization = !right.id().equals(rightId);
            if (leftSpecialization != rightSpecialization) {
                int parentFirst = leftSpecialization ? 1 : -1;
                // TableView reverses the comparator for descending sort.
                return descendingTableSort ? -parentFirst : parentFirst;
            }
            return collator.compare(left.name(), right.name());
        };
    }

    private static String familyId(String id) {
        int separator = id.indexOf(':');
        return separator < 0 ? id : id.substring(0, separator);
    }

    private static boolean validSpecializationName(String name) {
        return !name.isEmpty() && name.length() <= 80 && name.codePoints().noneMatch(Character::isISOControl);
    }

    public static List<SkillDefinition> all() {
        return List.of(
                skill("concentration", "Концентрация", "Навыки восприятия", "ВОЛ", 1, true),
                skill("conceal", "Скрытие/раскрытие объекта", "Навыки восприятия", "ИНТ", 1, false),
                skill("lip_reading", "Чтение по губам", "Навыки восприятия", "ИНТ", 1, false),
                skill("perception", "Внимательность", "Навыки восприятия", "ИНТ", 1, true),
                skill("tracking", "Выслеживание", "Навыки восприятия", "ИНТ", 1, false),

                skill("athletics", "Атлетика", "Физические навыки", "ЛВК", 1, true),
                skill("contortionist", "Акробатика", "Физические навыки", "ЛВК", 1, false),
                skill("dance", "Танец", "Физические навыки", "ЛВК", 1, false),
                skill("endurance", "Выносливость", "Физические навыки", "ВОЛ", 1, false),
                skill("resist", "Сопротивление пыткам/наркотикам", "Физические навыки", "ВОЛ", 1, false),
                skill("stealth", "Скрытность", "Физические навыки", "ЛВК", 1, true),

                skill("drive_land", "Вождение", "Навыки управления", "РЕА", 1, false),
                skill("pilot_air", "Пилотирование", "Навыки управления", "РЕА", 2, false),
                skill("pilot_sea", "Судоходство", "Навыки управления", "РЕА", 1, false),
                skill("riding", "Верховая езда", "Навыки управления", "РЕА", 1, false),

                skill("accounting", "Бухгалтерия", "Образовательные навыки", "ИНТ", 1, false),
                skill("animal_handling", "Обращение с животными", "Образовательные навыки", "ИНТ", 1, false),
                skill("bureaucracy", "Бюрократия", "Образовательные навыки", "ИНТ", 1, false),
                skill("business", "Бизнес", "Образовательные навыки", "ИНТ", 1, false),
                skill("composition", "Композиция", "Образовательные навыки", "ИНТ", 1, false),
                skill("criminology", "Криминология", "Образовательные навыки", "ИНТ", 1, false),
                skill("cryptography", "Криптография", "Образовательные навыки", "ИНТ", 1, false),
                skill("deduction", "Дедукция", "Образовательные навыки", "ИНТ", 1, false),
                skill("education", "Образование", "Образовательные навыки", "ИНТ", 1, true),
                skill("gambling", "Азартные игры", "Образовательные навыки", "ИНТ", 1, false),
                skill("language", "Язык (уличный сленг)", "Образовательные навыки", "ИНТ", 1, true),
                skill("library_search", "Поиск в библиотеке", "Образовательные навыки", "ИНТ", 1, false),
                skill("local_expert", "Знание местности (Твой дом)", "Образовательные навыки", "ИНТ", 1, true),
                skill("science", "Наука", "Образовательные навыки", "ИНТ", 1, false),
                skill("tactics", "Тактика", "Образовательные навыки", "ИНТ", 1, false),
                skill("wilderness", "Выживание в пустыне", "Образовательные навыки", "ИНТ", 1, false),

                skill("brawling", "Рукопашный бой", "Ближний бой", "ЛВК", 1, true),
                skill("evasion", "Уклонение", "Ближний бой", "ЛВК", 1, true),
                skill("martial_arts", "Боевые искусства", "Ближний бой", "ЛВК", 2, false),
                skill("melee", "Оружие ближнего боя", "Ближний бой", "ЛВК", 1, false),

                skill("acting", "Актёрское мастерство", "Социальные навыки", "ХАР", 1, false),
                skill("wardrobe", "Гардероб и стиль", "Социальные навыки", "ХАР", 1, false),
                skill("bribery", "Подкуп", "Социальные навыки", "ХАР", 1, false),
                skill("conversation", "Общение", "Социальные навыки", "ЭМП", 1, true),
                skill("human_perception", "Проницательность", "Социальные навыки", "ЭМП", 1, true),
                skill("interrogation", "Допрос", "Социальные навыки", "ХАР", 1, false),
                skill("persuasion", "Убеждение", "Социальные навыки", "ХАР", 1, true),
                skill("personal_grooming", "Уход за собой", "Социальные навыки", "ХАР", 1, false),
                skill("streetwise", "Знание улиц", "Социальные навыки", "ХАР", 1, false),
                skill("trading", "Торговля", "Социальные навыки", "ХАР", 1, false),

                skill("air_tech", "Авиационные технологии", "Технические навыки", "ТЕХ", 1, false),
                skill("basic_tech", "Знание техники", "Технические навыки", "ТЕХ", 1, false),
                skill("cybertech", "Кибертехника", "Технические навыки", "ТЕХ", 1, false),
                skill("demolitions", "Подрывник", "Технические навыки", "ТЕХ", 2, false),
                skill("electronics", "Электроника/Безопасность", "Технические навыки", "ТЕХ", 2, false),
                skill("first_aid", "Первая помощь", "Технические навыки", "ТЕХ", 1, true),
                skill("forgery", "Фальсификация", "Технические навыки", "ТЕХ", 1, false),
                skill("land_tech", "Автомеханика", "Технические навыки", "ТЕХ", 1, false),
                skill("paint", "Художественное ремесло", "Технические навыки", "ТЕХ", 1, false),
                skill("paramedic", "Парамедик", "Технические навыки", "ТЕХ", 2, false),
                skill("photo", "Кино- и фототехника", "Технические навыки", "ТЕХ", 1, false),
                skill("pick_lock", "Взлом замков", "Технические навыки", "ТЕХ", 1, false),
                skill("pick_pocket", "Карманник", "Технические навыки", "ТЕХ", 1, false),
                skill("sea_tech", "Морские технологии", "Технические навыки", "ТЕХ", 1, false),
                skill("weaponstech", "Оружейник", "Технические навыки", "ТЕХ", 1, false),

                skill("archery", "Стрельба из лука", "Дальний бой", "РЕА", 1, false),
                skill("autofire", "Автоматический огонь", "Дальний бой", "РЕА", 2, false),
                skill("handgun", "Пистолеты", "Дальний бой", "РЕА", 1, false),
                skill("heavy_weapons", "Оружие крупного калибра", "Дальний бой", "РЕА", 2, false),
                skill("shoulder_arms", "Тактическое оружие", "Дальний бой", "РЕА", 1, false),

                skill("play_instrument", "Игра на инструменте", "Сценические навыки", "ТЕХ", 1, false)
        );
    }

    private static SkillDefinition skill(
            String id, String name, String group, String stat, int multiplier, boolean basic
    ) {
        return new SkillDefinition(id, name, group, stat, multiplier, basic);
    }
}
