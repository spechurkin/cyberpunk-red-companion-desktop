package io.github.spechurkin.red_companion.model;

import java.io.Serial;
import java.io.Serializable;

public final class WeaponEntry implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private String catalogId;
    private String name;
    private String skill;
    private String damage;
    private String magazine;
    private int rateOfFire;
    private String source;

    public WeaponEntry() {
    }

    public WeaponEntry(CatalogItem item) {
        catalogId = item.id();
        name = item.name();
        skill = item.skill();
        damage = item.damage();
        magazine = item.magazine();
        rateOfFire = item.rateOfFire();
        source = item.sourceReference();
    }

    public String getCatalogId() {
        return catalogId;
    }

    public void setCatalogId(String catalogId) {
        this.catalogId = catalogId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSkill() {
        return skill;
    }

    public void setSkill(String skill) {
        this.skill = skill;
    }

    public String getDamage() {
        return damage;
    }

    public void setDamage(String damage) {
        this.damage = damage;
    }

    public String getMagazine() {
        return magazine;
    }

    public void setMagazine(String magazine) {
        this.magazine = magazine;
    }

    public int getRateOfFire() {
        return rateOfFire;
    }

    public void setRateOfFire(int rateOfFire) {
        this.rateOfFire = Math.max(0, rateOfFire);
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }
}
