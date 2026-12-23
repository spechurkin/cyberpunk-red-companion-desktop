package io.github.spechurkin.red_companion.model;

import java.io.Serializable;
import java.util.Set;

public record CatalogItem(
        String id,
        String name,
        String category,
        String source,
        int page,
        int price,
        String skill,
        String damage,
        String magazine,
        int rateOfFire,
        int stoppingPower,
        int humanityLoss,
        String details
) implements Serializable {
    private static final Set<String> CYBERWARE_CATEGORIES = Set.of(
            "Стилевые импланты",
            "Нейроимплант",
            "Система кибераудио",
            "Киберглаз",
            "Киберрука",
            "Кибернога",
            "Киберрука/Кибернога",
            "Внутренние киберимпланты",
            "Внешние киберимпланты",
            "Боргимплант",
            "Экзоскелет"
    );

    public String sourceReference() {
        return page > 0 ? source + ", стр. " + page : source;
    }

    public String priceLabel() {
        return price > 0 ? String.format("%,d eb", price).replace(',', ' ') : "—";
    }

    public boolean isWeapon() {
        return category.equals("Оружие") || category.equals("Взрывчатка");
    }

    public boolean isCyberware() {
        return !"chrome-elf4nt".equals(id) && CYBERWARE_CATEGORIES.contains(category);
    }
}
