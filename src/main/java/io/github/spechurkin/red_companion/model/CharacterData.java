package io.github.spechurkin.red_companion.model;

import java.io.*;
import java.util.*;

public final class CharacterData implements Serializable {
    public static final List<String> STAT_CODES = List.of(
            "ИНТ", "РЕА", "ЛВК", "ТЕХ", "ХАР", "ВОЛ", "УДА", "СКО", "ТЕЛ", "ЭМП"
    );
    @Serial
    private static final long serialVersionUID = 1L;
    private final Map<String, Integer> stats = new LinkedHashMap<>();
    private final Map<String, Integer> skills = new LinkedHashMap<>();
    private final List<OwnedItem> inventory = new ArrayList<>();
    private final List<WeaponEntry> weapons = new ArrayList<>();
    private final List<CyberwareEntry> cyberware = new ArrayList<>();
    private String id = UUID.randomUUID().toString();
    private String name = "Новый персонаж";
    private String handle = "";
    private byte[] avatarImage;
    // Legacy fields are retained so existing characters.dat files remain readable.
    private String role = "Соло";
    private int roleRank = 4;
    private List<RoleEntry> roles = new ArrayList<>(List.of(new RoleEntry("Соло", 4)));
    private int currentHp;
    private int currentHumanity;
    private int improvementPoints;
    private int cash = 2_550;
    private int armorHead;
    private int armorBody;
    private String biography = "";
    private String notes = "";

    public CharacterData() {
        for (String code : STAT_CODES) {
            stats.put(code, 6);
        }
        currentHp = maximumHp();
        currentHumanity = maximumHumanity();
    }

    public static CharacterData createDefault() {
        var character = new CharacterData();
        character.name = "Новый персонаж";
        return character;
    }

    public int stat(String code) {
        Integer value = stats.get(code);
        return value == null ? 0 : value;
    }

    public int skill(String id) {
        Integer value = skills.get(id);
        return value == null ? 0 : value;
    }

    public int maximumHp() {
        return 10 + 5 * (int) Math.ceil((stat("ТЕЛ") + stat("ВОЛ")) / 2.0);
    }

    public int seriouslyWoundedThreshold() {
        return (int) Math.ceil(maximumHp() / 2.0);
    }

    public int maximumHumanity() {
        int maximumHumanityLoss = cyberware.stream()
                .filter(item -> item.isInstalled() && item.getHumanityLoss() > 0)
                .mapToInt(item -> {
                    if ("chrome-elf4nt".equals(item.getCatalogId())) {
                        return 0;
                    }
                    return switch (item.getCategory()) {
                        case "Боргимплант", "Экзоскелет" -> 4;
                        default -> 2;
                    };
                })
                .sum();
        return Math.max(0, stat("ЭМП") * 10 - maximumHumanityLoss);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name == null || name.isBlank() ? "Без имени" : name.strip();
    }

    public String getHandle() {
        return handle;
    }

    public void setHandle(String handle) {
        this.handle = handle == null ? "" : handle;
    }

    public byte[] getAvatarImage() {
        return avatarImage == null ? null : avatarImage.clone();
    }

    public void setAvatarImage(byte[] avatarImage) {
        this.avatarImage = avatarImage == null || avatarImage.length == 0 ? null : avatarImage.clone();
    }

    public String getRole() {
        return getRoles().getFirst().getRole();
    }

    public void setRole(String role) {
        getRoles().getFirst().setRole(role);
        syncLegacyRole();
    }

    public int getRoleRank() {
        return getRoles().getFirst().getRank();
    }

    public void setRoleRank(int roleRank) {
        getRoles().getFirst().setRank(roleRank);
        syncLegacyRole();
    }

    public List<RoleEntry> getRoles() {
        migrateLegacyRoleIfNeeded();
        return roles;
    }

    public void setRoles(List<RoleEntry> values) {
        var replacement = new ArrayList<RoleEntry>();
        if (values != null) {
            for (RoleEntry value : values) {
                if (value != null && replacement.stream()
                        .noneMatch(existing -> existing.getRole().equals(value.getRole()))) {
                    replacement.add(new RoleEntry(value.getRole(), value.getRank()));
                }
            }
        }
        if (replacement.isEmpty()) {
            replacement.add(new RoleEntry(role, roleRank));
        }
        roles = replacement;
        syncLegacyRole();
    }

    public int getCurrentHp() {
        return currentHp;
    }

    public void setCurrentHp(int currentHp) {
        this.currentHp = Math.max(0, Math.min(maximumHp(), currentHp));
    }

    public int getCurrentHumanity() {
        return currentHumanity;
    }

    public void setCurrentHumanity(int currentHumanity) {
        this.currentHumanity = Math.max(0, Math.min(maximumHumanity(), currentHumanity));
    }

    public int getImprovementPoints() {
        return improvementPoints;
    }

    public void setImprovementPoints(int improvementPoints) {
        this.improvementPoints = Math.max(0, improvementPoints);
    }

    public int getCash() {
        return cash;
    }

    public void setCash(int cash) {
        this.cash = Math.max(0, cash);
    }

    public int getArmorHead() {
        return armorHead;
    }

    public void setArmorHead(int armorHead) {
        this.armorHead = Math.max(0, armorHead);
    }

    public int getArmorBody() {
        return armorBody;
    }

    public void setArmorBody(int armorBody) {
        this.armorBody = Math.max(0, armorBody);
    }

    public String getBiography() {
        return biography;
    }

    public void setBiography(String biography) {
        this.biography = biography == null ? "" : biography;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes == null ? "" : notes;
    }

    public Map<String, Integer> getStats() {
        return stats;
    }

    public Map<String, Integer> getSkills() {
        return skills;
    }

    public List<OwnedItem> getInventory() {
        return inventory;
    }

    public List<WeaponEntry> getWeapons() {
        return weapons;
    }

    public List<CyberwareEntry> getCyberware() {
        return cyberware;
    }

    private void migrateLegacyRoleIfNeeded() {
        if (roles == null) {
            roles = new ArrayList<>();
        }
        var normalizedRoles = new ArrayList<RoleEntry>();
        for (RoleEntry value : roles) {
            if (value != null && normalizedRoles.stream()
                    .noneMatch(existing -> existing.getRole().equals(value.getRole()))) {
                normalizedRoles.add(value);
            }
        }
        if (normalizedRoles.isEmpty()) {
            normalizedRoles.add(new RoleEntry(role, roleRank));
        }
        roles = normalizedRoles;
    }

    private void syncLegacyRole() {
        migrateLegacyRoleIfNeeded();
        role = roles.getFirst().getRole();
        roleRank = roles.getFirst().getRank();
    }

    @Serial
    private void writeObject(ObjectOutputStream output) throws IOException {
        syncLegacyRole();
        output.defaultWriteObject();
    }

    @Serial
    private void readObject(ObjectInputStream input) throws IOException, ClassNotFoundException {
        input.defaultReadObject();
        migrateLegacyRoleIfNeeded();
        syncLegacyRole();
    }

    @Override
    public String toString() {
        return handle == null || handle.isBlank() ? name : name + "  //  " + handle;
    }
}
