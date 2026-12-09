package com.packwise.model;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * Represents an individual item that can be packed into a Luggage container.
 * Supports manual customization of weight and volume by the user.
 */
public class PackableItem {
    private final String id;
    private String name;
    private String category;
    private double weightKg;
    private double volumeL;
    private int liquidMl;
    private final Set<ItemTag> tags;

    public PackableItem(String name, String category, double weightKg, double volumeL, int liquidMl, Set<ItemTag> tags) {
        this(UUID.randomUUID().toString().substring(0, 8), name, category, weightKg, volumeL, liquidMl, tags);
    }

    public PackableItem(String id, String name, String category, double weightKg, double volumeL, int liquidMl, Set<ItemTag> tags) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Item name cannot be blank.");
        }
        if (weightKg < 0 || volumeL < 0 || liquidMl < 0) {
            throw new IllegalArgumentException("Weight, volume, and liquid amount cannot be negative.");
        }
        this.id = id;
        this.name = name.trim();
        this.category = (category == null || category.isBlank()) ? "Custom" : category.trim();
        this.weightKg = round2(weightKg);
        this.volumeL = round2(volumeL);
        this.liquidMl = liquidMl;
        this.tags = (tags == null || tags.isEmpty()) ? EnumSet.noneOf(ItemTag.class) : EnumSet.copyOf(tags);
        if (liquidMl > 0) {
            this.tags.add(ItemTag.LIQUID);
        }
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name != null && !name.isBlank()) {
            this.name = name.trim();
        }
    }

    public String getCategory() {
        return category;
    }

    public String getItemType() {
        return "GENERAL";
    }

    public double getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(double weightKg) {
        if (weightKg < 0) {
            throw new IllegalArgumentException("Weight cannot be negative.");
        }
        this.weightKg = round2(weightKg);
    }

    public double getVolumeL() {
        return volumeL;
    }

    public void setVolumeL(double volumeL) {
        if (volumeL < 0) {
            throw new IllegalArgumentException("Volume cannot be negative.");
        }
        this.volumeL = round2(volumeL);
    }

    public int getLiquidMl() {
        return liquidMl;
    }

    public void setLiquidMl(int liquidMl) {
        if (liquidMl < 0) {
            throw new IllegalArgumentException("Liquid ml cannot be negative.");
        }
        this.liquidMl = liquidMl;
        if (liquidMl > 0) {
            this.tags.add(ItemTag.LIQUID);
        }
    }

    public Set<ItemTag> getTags() {
        return Collections.unmodifiableSet(tags);
    }

    public boolean hasTag(ItemTag tag) {
        return tags.contains(tag);
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
