package io.github.spechurkin.red_companion.model;

import java.io.Serial;
import java.io.Serializable;
import java.io.IOException;
import java.io.ObjectInputStream;

public final class OwnedItem implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private String catalogId;
    private String name;
    private String category;
    private int quantity;
    private boolean equipped;
    private String source;
    private int price;
    private String notes;

    public OwnedItem() {
    }

    public OwnedItem(CatalogItem item) {
        catalogId = item.id();
        name = item.name();
        category = item.category();
        quantity = 1;
        source = item.sourceReference();
        price = item.price();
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
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = Math.max(1, quantity);
    }

    public boolean isEquipped() {
        return equipped;
    }

    public void setEquipped(boolean equipped) {
        this.equipped = equipped;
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

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    @Serial
    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        if ("chrome-marking-scent".equals(catalogId) && "Снаряжение".equals(category)) {
            category = "Боеприпасы";
        }
    }
}
