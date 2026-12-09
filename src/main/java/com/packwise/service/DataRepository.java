package com.packwise.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.PackableItem;
import com.packwise.model.PackableItemFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Loads curated local JSON datasets (destinations and starter item templates) from classpath resources.
 */
public class DataRepository {
    private final List<Destination> destinations;
    private final List<ItemTemplate> itemTemplates;

    public DataRepository() {
        ObjectMapper mapper = new ObjectMapper();
        this.destinations = loadList(mapper, "/data/destinations.json", new TypeReference<List<Destination>>() {});
        this.itemTemplates = loadList(mapper, "/data/items.json", new TypeReference<List<ItemTemplate>>() {});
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

    public List<Destination> getDestinations() {
        return Collections.unmodifiableList(destinations);
    }

    public Optional<Destination> findDestinationByCode(String code) {
        if (code == null) {
            return Optional.empty();
        }
        return destinations.stream()
                .filter(d -> d.getCode().equalsIgnoreCase(code.trim()))
                .findFirst();
    }

    public List<ItemTemplate> getItemTemplates() {
        return Collections.unmodifiableList(itemTemplates);
    }

    /**
     * DTO matching entries in /data/items.json.
     */
    public static class ItemTemplate {
        public String id;
        public String name;
        public String category;
        public double weightKg;
        public double volumeL;
        public int liquidMl;
        public int batteryMah;
        public List<String> tags = new ArrayList<>();
        public List<String> seasons = new ArrayList<>();
        public List<String> purposes = new ArrayList<>();
        public boolean scalesWithDays;

        public PackableItem toPackableItem(int durationDays) {
            int multiplier = scalesWithDays ? Math.min(Math.max(durationDays, 1), 10) : 1;
            String displayName = scalesWithDays
                    ? name.replace("(per day)", "x" + multiplier).trim()
                    : name;

            Set<ItemTag> parsedTags = EnumSet.noneOf(ItemTag.class);
            if (tags != null) {
                for (String t : tags) {
                    parsedTags.add(ItemTag.valueOf(t));
                }
            }

            return PackableItemFactory.create(
                    null,
                    displayName,
                    category,
                    weightKg * multiplier,
                    volumeL * multiplier,
                    liquidMl,
                    batteryMah,
                    parsedTags
            );
        }
    }
}
