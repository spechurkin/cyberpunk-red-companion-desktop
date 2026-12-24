package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.CharacterData;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public final class CharacterStore {
    private final Path dataFile;

    public CharacterStore() {
        this(defaultDataFile());
    }

    public CharacterStore(Path dataFile) {
        this.dataFile = dataFile;
    }

    private static Path defaultDataFile() {
        String appData = System.getenv("APPDATA");
        Path root = appData == null || appData.isBlank()
                ? Path.of(System.getProperty("user.home"), ".cyberpunk-red-companion")
                : Path.of(appData, "CyberpunkRedCompanion");
        return root.resolve("characters.dat");
    }

    public List<CharacterData> load() {
        if (!Files.isRegularFile(dataFile)) {
            return new ArrayList<>();
        }
        try (var input = new ObjectInputStream(Files.newInputStream(dataFile))) {
            Object value = input.readObject();
            if (value instanceof List<?> values) {
                var characters = new ArrayList<CharacterData>();
                for (Object item : values) {
                    if (item instanceof CharacterData character) {
                        characters.add(character);
                    }
                }
                return characters;
            }
            throw new IOException("Неизвестный формат файла данных");
        } catch (IOException | ClassNotFoundException error) {
            throw new IllegalStateException("Не удалось загрузить персонажей из " + dataFile, error);
        }
    }

    public void save(List<CharacterData> characters) {
        Path temporary = null;
        try {
            Path parent = dataFile.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            temporary = dataFile.resolveSibling(dataFile.getFileName() + ".tmp");
            try (var output = new ObjectOutputStream(Files.newOutputStream(temporary))) {
                output.writeObject(new ArrayList<>(characters));
            }
            try {
                Files.move(
                        temporary, dataFile,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );
            } catch (IOException unsupportedAtomicMove) {
                Files.move(temporary, dataFile, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException error) {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException cleanupError) {
                    error.addSuppressed(cleanupError);
                }
            }
            throw new IllegalStateException("Не удалось сохранить персонажей в " + dataFile, error);
        }
    }

    public Path dataFile() {
        return dataFile;
    }
}
