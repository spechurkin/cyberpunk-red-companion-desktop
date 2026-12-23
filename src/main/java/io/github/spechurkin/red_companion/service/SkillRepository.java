package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.SkillDefinition;

import java.util.List;

public final class SkillRepository {
    private SkillRepository() {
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
