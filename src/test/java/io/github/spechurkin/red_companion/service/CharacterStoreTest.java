package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.CharacterData;
import io.github.spechurkin.red_companion.model.RoleEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CharacterStoreTest {
    @Test
    void savesAndLoadsCharacters(@TempDir Path directory) {
        var store = new CharacterStore(directory.resolve("characters.dat"));
        var character = new CharacterData();
        character.setName("Рэйвен");
        character.setHandle("Призрак");
        character.setAvatarImage(new byte[]{1, 2, 3, 4});
        character.getStats().put("РЕА", 8);
        character.getRoles().add(new RoleEntry("Фиксер", 3));

        store.save(List.of(character));
        var loaded = store.load();

        assertEquals(1, loaded.size());
        assertEquals("Рэйвен", loaded.getFirst().getName());
        assertEquals("Призрак", loaded.getFirst().getHandle());
        assertArrayEquals(new byte[]{1, 2, 3, 4}, loaded.getFirst().getAvatarImage());
        assertEquals(8, loaded.getFirst().stat("РЕА"));
        assertEquals(2, loaded.getFirst().getRoles().size());
        assertEquals("Фиксер", loaded.getFirst().getRoles().getLast().getRole());
        assertEquals(3, loaded.getFirst().getRoles().getLast().getRank());
    }
}
