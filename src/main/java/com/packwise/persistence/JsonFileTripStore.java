package com.packwise.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

/**
 * Keeps the trip in one local JSON file (by default ~/.packwise/trip.json).
 * Each save writes a temporary file first and then replaces the old one, so a crash
 * mid-save never leaves a half-written trip behind.
 */
public class JsonFileTripStore implements TripStore {
    private final Path file;
    private final ObjectMapper mapper;

    public JsonFileTripStore(Path file) {
        if (file == null) {
            throw new IllegalArgumentException("A file path is required.");
        }
        this.file = file.toAbsolutePath();
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    }

    public Path getFile() {
        return file;
    }

    @Override
    public void save(TripSnapshot snapshot) {
        try {
            Path folder = file.getParent();
            if (folder != null) {
                Files.createDirectories(folder);
            }
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            mapper.writeValue(temp.toFile(), snapshot);
            moveIntoPlace(temp);
        } catch (IOException e) {
            throw new IllegalStateException("Could not save trip to " + file + ": " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<TripSnapshot> load() {
        if (!Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(mapper.readValue(file.toFile(), TripSnapshot.class));
        } catch (IOException e) {
            throw new IllegalStateException("Saved trip in " + file + " is unreadable: " + e.getMessage(), e);
        }
    }

    private void moveIntoPlace(Path temp) throws IOException {
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
