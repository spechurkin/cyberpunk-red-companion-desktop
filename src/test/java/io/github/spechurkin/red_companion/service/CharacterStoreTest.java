package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.CharacterData;
import io.github.spechurkin.red_companion.model.OwnedItem;
import io.github.spechurkin.red_companion.model.RoleEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CharacterStoreTest {
    @Test
    void leavesDamagedSaveUntouchedWhenLoadingFails(@TempDir Path directory) throws Exception {
        Path file = directory.resolve("characters.dat");
        byte[] damaged = {0, 1, 2, 3};
        Files.write(file, damaged);
        var store = new CharacterStore(file);

        assertThrows(IllegalStateException.class, store::load);
        assertArrayEquals(damaged, Files.readAllBytes(file));
    }

    @Test
    void savesAndLoadsCharacters(@TempDir Path directory) {
        var store = new CharacterStore(directory.resolve("characters.dat"));
        var character = new CharacterData();
        character.setName("Рэйвен");
        character.setHandle("Призрак");
        character.setAvatarImage(new byte[]{1, 2, 3, 4});
        character.getStats().put("РЕА", 8);
        character.getSkills().put("language", 2);
        character.getSkills().put("language:Японский", 4);
        character.getSkills().put("language:Английский", 6);
        character.getRoles().add(new RoleEntry("Фиксер", 3));

        store.save(List.of(character));
        var loaded = store.load();

        assertEquals(1, loaded.size());
        assertEquals("Рэйвен", loaded.getFirst().getName());
        assertEquals("Призрак", loaded.getFirst().getHandle());
        assertArrayEquals(new byte[]{1, 2, 3, 4}, loaded.getFirst().getAvatarImage());
        assertEquals(8, loaded.getFirst().stat("РЕА"));
        assertEquals(2, loaded.getFirst().skill("language"));
        assertEquals(4, loaded.getFirst().skill("language:Японский"));
        assertEquals(6, loaded.getFirst().skill("language:Английский"));
        assertEquals(2, loaded.getFirst().getRoles().size());
        assertEquals("Фиксер", loaded.getFirst().getRoles().getLast().getRole());
        assertEquals(3, loaded.getFirst().getRoles().getLast().getRank());
    }

    @Test
    void migratesOldMarkingScentCategoryWithoutChangingInventoryData(@TempDir Path directory) {
        var store = new CharacterStore(directory.resolve("characters.dat"));
        var character = new CharacterData();
        var item = new OwnedItem();
        item.setCatalogId("chrome-marking-scent");
        item.setName("Маркер");
        item.setCategory("Снаряжение");
        item.setQuantity(3);
        item.setNotes("Личная заметка");
        character.getInventory().add(item);

        store.save(List.of(character));
        var restored = store.load().getFirst().getInventory().getFirst();
        assertEquals("Боеприпасы", restored.getCategory());
        assertEquals("Маркер", restored.getName());
        assertEquals(3, restored.getQuantity());
        assertEquals("Личная заметка", restored.getNotes());
    }

    @Test
    void savesRelativeFilenameWithoutParentDirectory() throws Exception {
        Path relative = Path.of("cpr-store-test-" + UUID.randomUUID() + ".dat");
        var store = new CharacterStore(relative);
        try {
            var character = new CharacterData();
            character.setName("Одиночный файл");
            store.save(List.of(character));
            assertEquals("Одиночный файл", store.load().getFirst().getName());
        } finally {
            Files.deleteIfExists(relative);
            Files.deleteIfExists(relative.resolveSibling(relative.getFileName() + ".tmp"));
        }
    }

    @Test
    void removesTemporaryFileWhenSaveMoveFails(@TempDir Path directory) throws Exception {
        Path target = directory.resolve("characters.dat");
        Files.createDirectories(target.resolve("blocker"));
        var store = new CharacterStore(target);

        assertThrows(IllegalStateException.class, () -> store.save(List.of(new CharacterData())));
        assertFalse(Files.exists(directory.resolve("characters.dat.tmp")));
    }

    @Test
    void migratesLegacyRoleNamesOnLoad(@TempDir Path directory) {
        var store = new CharacterStore(directory.resolve("characters.dat"));
        var character = new CharacterData();
        character.setRoles(List.of(
                new RoleEntry("Рокер", 3),
                new RoleEntry("Правоохранитель", 2),
                new RoleEntry("Корпорат", 4)
        ));

        store.save(List.of(character));
        var roles = store.load().getFirst().getRoles();
        assertEquals(List.of("Рокербой", "Законник", "Менеджер"),
                roles.stream().map(RoleEntry::getRole).toList());
    }
}
