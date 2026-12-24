package io.github.spechurkin.red_companion.model;

import java.io.Serial;
import java.io.Serializable;

public final class CyberwareEntry implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private String catalogId;
    private String name;
    private String category;
    private String source;
    private int price;
    private int humanityLoss;
    private boolean installed;
    private String notes;

    public CyberwareEntry() {
    }

    public CyberwareEntry(CatalogItem item) {
        catalogId = item.id();
        name = item.name();
        category = item.category();
        source = item.sourceReference();
        price = item.price();
        humanityLoss = item.humanityLoss();
        notes = item.details();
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

    public String getCategory() {
        return category == null || category.isBlank() ? "Киберимплант" : category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public int getPrice() {
        return price;
    }

    public void setPrice(int price) {
        this.price = Math.max(0, price);
    }

    public int getHumanityLoss() {
        return humanityLoss;
    }

    public void setHumanityLoss(int humanityLoss) {
        this.humanityLoss = Math.max(0, humanityLoss);
    }

    public boolean isInstalled() {
        return installed;
    }

    public void setInstalled(boolean installed) {
        this.installed = installed;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
