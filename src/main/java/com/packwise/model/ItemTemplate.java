package com.packwise.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * One entry of the local starter-item catalog (/data/items.json).
 * Knows which seasons and trip purposes it suits, and how to turn itself into a PackableItem.
 */
public class ItemTemplate {
    /** Wildcard used in the catalog for "every season" or "every purpose". */
    public static final String ANY = "ALL";
    /** Items that scale with trip length stop growing after this many days. */
    public static final int MAX_SCALED_DAYS = 10;

    private String id;
    private String name;
    private String category;
    private double weightKg;
    private double volumeL;
    private int liquidMl;
    private int batteryMah;
    private List<String> tags = new ArrayList<>();
    private List<String> seasons = new ArrayList<>();
    private List<String> purposes = new ArrayList<>();
    private boolean scalesWithDays;

    /** Used by the JSON loader. */
    private ItemTemplate() {
    }

    public ItemTemplate(String id, String name, String category, double weightKg, double volumeL, int liquidMl,
                        int batteryMah, List<String> tags, List<String> seasons, List<String> purposes,
                        boolean scalesWithDays) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.weightKg = weightKg;
        this.volumeL = volumeL;
        this.liquidMl = liquidMl;
        this.batteryMah = batteryMah;
        this.tags = tags != null ? new ArrayList<>(tags) : new ArrayList<>();
        this.seasons = seasons != null ? new ArrayList<>(seasons) : new ArrayList<>();
        this.purposes = purposes != null ? new ArrayList<>(purposes) : new ArrayList<>();
        this.scalesWithDays = scalesWithDays;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public double getWeightKg() {
        return weightKg;
    }

    public double getVolumeL() {
        return volumeL;
    }

    public int getLiquidMl() {
        return liquidMl;
    }

    public int getBatteryMah() {
        return batteryMah;
    }

    public List<String> getTags() {
        return Collections.unmodifiableList(tags);
    }

    public List<String> getSeasons() {
        return Collections.unmodifiableList(seasons);
    }

    public List<String> getPurposes() {
        return Collections.unmodifiableList(purposes);
    }

    public boolean isScalesWithDays() {
        return scalesWithDays;
    }

    /** True when this template belongs in a starter list for the given season and purpose. */
    public boolean matches(Season season, TripPurpose purpose) {
        boolean seasonOk = seasons.contains(ANY) || seasons.contains(season.name());
        boolean purposeOk = purposes.contains(ANY) || purposes.contains(purpose.name());
        return seasonOk && purposeOk;
    }

    /**
     * Creates a fresh item of the right type (liquid, battery or general, via PackableItemFactory),
     * scaling per-day items by the trip length (capped at 10 days).
     */
    public PackableItem toPackableItem(int durationDays) {
        int multiplier = scalesWithDays ? Math.min(Math.max(durationDays, 1), MAX_SCALED_DAYS) : 1;
        String displayName = scalesWithDays
                ? name.replace("(per day)", "x" + multiplier).trim()
                : name;

        Set<ItemTag> parsedTags = EnumSet.noneOf(ItemTag.class);
        for (String tag : tags) {
            parsedTags.add(ItemTag.valueOf(tag));
        }

        return PackableItemFactory.create(null, displayName, category, weightKg * multiplier,
                volumeL * multiplier, liquidMl, batteryMah, parsedTags);
    }
}
