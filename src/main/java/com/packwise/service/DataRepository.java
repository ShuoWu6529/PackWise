package com.packwise.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.packwise.model.Destination;
import com.packwise.model.ItemTemplate;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Loads the curated local JSON datasets (destinations and starter item templates) from classpath resources.
 */
public class DataRepository implements CatalogRepository {
    private static final String DESTINATIONS_PATH = "/data/destinations.json";
    private static final String ITEMS_PATH = "/data/items.json";

    private final List<Destination> destinations;
    private final List<ItemTemplate> itemTemplates;

    public DataRepository() {
        ObjectMapper mapper = new ObjectMapper();
        this.destinations = loadList(mapper, DESTINATIONS_PATH, new TypeReference<List<Destination>>() {});
        this.itemTemplates = loadList(mapper, ITEMS_PATH, new TypeReference<List<ItemTemplate>>() {});
    }

    private <T> List<T> loadList(ObjectMapper mapper, String resourcePath, TypeReference<List<T>> typeRef) {
        try (InputStream is = getClass().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new IllegalStateException("Missing resource file: " + resourcePath);
            }
            return mapper.readValue(is, typeRef);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read resource: " + resourcePath, e);
        }
    }

    @Override
    public List<Destination> getDestinations() {
        return Collections.unmodifiableList(destinations);
    }

    @Override
    public Optional<Destination> findDestinationByCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        return destinations.stream()
                .filter(d -> d.getCode().equalsIgnoreCase(code.trim()))
                .findFirst();
    }

    @Override
    public List<ItemTemplate> getItemTemplates() {
        return Collections.unmodifiableList(itemTemplates);
    }
}
