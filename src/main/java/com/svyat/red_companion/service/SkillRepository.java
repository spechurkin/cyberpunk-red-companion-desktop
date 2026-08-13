package com.svyat.red_companion.service;

import com.svyat.red_companion.model.SkillDefinition;

import java.util.List;

public final class SkillRepository {
    private SkillRepository() {
    }

    public static List<SkillDefinition> all() {
        return List.of(
                skill("concentration", "Концентрация", "Внимание", "ВОЛ", 1, true),
                skill("conceal", "Скрыть/Обнаружить предмет", "Внимание", "ИНТ", 1, false),
                skill("lip_reading", "Чтение по губам", "Внимание", "ИНТ", 1, false),
                skill("perception", "Внимательность", "Внимание", "ИНТ", 1, true),
                skill("tracking", "Выслеживание", "Внимание", "ИНТ", 1, false),

                skill("athletics", "Атлетика", "Движение", "ЛВК", 1, true),
                skill("contortionist", "Гибкость", "Движение", "ЛВК", 1, false),
                skill("dance", "Танец", "Движение", "ЛВК", 1, false),
                skill("endurance", "Выносливость", "Движение", "ВОЛ", 1, false),
                skill("resist", "Стойкость к пыткам/наркотикам", "Движение", "ВОЛ", 1, false),
                skill("stealth", "Скрытность", "Движение", "ЛВК", 1, true),

                skill("drive_land", "Вождение наземного транспорта", "Управление", "РЕА", 1, false),
                skill("pilot_air", "Пилотирование воздушного транспорта", "Управление", "РЕА", 2, false),
                skill("pilot_sea", "Пилотирование водного транспорта", "Управление", "РЕА", 1, false),
                skill("riding", "Верховая езда", "Управление", "РЕА", 1, false),

                skill("accounting", "Бухгалтерия", "Образование", "ИНТ", 1, false),
                skill("animal_handling", "Обращение с животными", "Образование", "ИНТ", 1, false),
                skill("bureaucracy", "Бюрократия", "Образование", "ИНТ", 1, false),
                skill("business", "Бизнес", "Образование", "ИНТ", 1, false),
                skill("composition", "Композиция", "Образование", "ИНТ", 1, false),
                skill("criminology", "Криминология", "Образование", "ИНТ", 1, false),
                skill("cryptography", "Криптография", "Образование", "ИНТ", 1, false),
                skill("deduction", "Дедукция", "Образование", "ИНТ", 1, false),
                skill("education", "Образование", "Образование", "ИНТ", 1, true),
                skill("gambling", "Азартные игры", "Образование", "ИНТ", 1, false),
                skill("language", "Язык (уличный сленг)", "Образование", "ИНТ", 1, true),
                skill("library_search", "Поиск в библиотеке", "Образование", "ИНТ", 1, false),
                skill("local_expert", "Знание района (родной район)", "Образование", "ИНТ", 1, true),
                skill("science", "Наука", "Образование", "ИНТ", 1, false),
                skill("tactics", "Тактика", "Образование", "ИНТ", 1, false),
                skill("wilderness", "Выживание в дикой природе", "Образование", "ИНТ", 1, false),

                skill("brawling", "Кулачный бой", "Ближний бой", "ЛВК", 1, true),
                skill("evasion", "Уклонение", "Ближний бой", "ЛВК", 1, true),
                skill("martial_arts", "Боевые искусства", "Ближний бой", "ЛВК", 2, false),
                skill("melee", "Оружие ближнего боя", "Ближний бой", "ЛВК", 1, false),

                skill("acting", "Актёрское мастерство", "Общение", "ХАР", 1, false),
                skill("bribery", "Подкуп", "Общение", "ХАР", 1, false),
                skill("conversation", "Беседа", "Общение", "ЭМП", 1, true),
                skill("human_perception", "Понимание людей", "Общение", "ЭМП", 1, true),
                skill("interrogation", "Допрос", "Общение", "ХАР", 1, false),
                skill("persuasion", "Убеждение", "Общение", "ХАР", 1, true),
                skill("personal_grooming", "Уход за собой", "Общение", "ХАР", 1, false),
                skill("streetwise", "Знание улиц", "Общение", "ХАР", 1, false),
                skill("trading", "Торговля", "Общение", "ХАР", 1, false),
                skill("wardrobe", "Стиль и гардероб", "Общение", "ХАР", 1, false),

                skill("air_tech", "Техника воздушного транспорта", "Техника", "ТЕХ", 1, false),
                skill("basic_tech", "Базовая техника", "Техника", "ТЕХ", 1, false),
                skill("cybertech", "Кибертехника", "Техника", "ТЕХ", 1, false),
                skill("demolitions", "Взрывчатка", "Техника", "ТЕХ", 2, false),
                skill("electronics", "Электроника/Системы безопасности", "Техника", "ТЕХ", 2, false),
                skill("first_aid", "Первая помощь", "Техника", "ТЕХ", 1, true),
                skill("forgery", "Подделка", "Техника", "ТЕХ", 1, false),
                skill("land_tech", "Техника наземного транспорта", "Техника", "ТЕХ", 1, false),
                skill("paint", "Рисование/Живопись/Скульптура", "Техника", "ТЕХ", 1, false),
                skill("paramedic", "Парамедик", "Техника", "ТЕХ", 2, false),
                skill("photo", "Фото и кино", "Техника", "ТЕХ", 1, false),
                skill("pick_lock", "Взлом замков", "Техника", "ТЕХ", 1, false),
                skill("pick_pocket", "Карманная кража", "Техника", "ТЕХ", 1, false),
                skill("sea_tech", "Техника водного транспорта", "Техника", "ТЕХ", 1, false),
                skill("weaponstech", "Оружейник", "Техника", "ТЕХ", 1, false),

                skill("archery", "Луки", "Дальний бой", "РЕА", 1, false),
                skill("autofire", "Автоматический огонь", "Дальний бой", "РЕА", 2, false),
                skill("handgun", "Пистолеты", "Дальний бой", "РЕА", 1, false),
                skill("heavy_weapons", "Тяжёлое оружие", "Дальний бой", "РЕА", 2, false),
                skill("shoulder_arms", "Тактическое оружие", "Дальний бой", "РЕА", 1, false),

                skill("play_instrument", "Игра на инструменте", "Исполнение", "ТЕХ", 1, false)
        );
    }

    private static SkillDefinition skill(
            String id, String name, String group, String stat, int multiplier, boolean basic
    ) {
        return new SkillDefinition(id, name, group, stat, multiplier, basic);
    }
}
