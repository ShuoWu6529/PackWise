package com.packwise.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Abstract base class for all luggage containers.
 * Demonstrates inheritance and composition with Dimensions and PackableItem.
 */
public abstract class Luggage {
    private final String id;
    private final String name;
    private final Dimensions dimensions;
    private final double maxCapacityL;
    private final double emptyWeightKg;
    private final List<PackableItem> items = new ArrayList<>();

    protected Luggage(String id, String name, Dimensions dimensions, double maxCapacityL, double emptyWeightKg) {
        if (maxCapacityL <= 0 || emptyWeightKg < 0) {
            throw new IllegalArgumentException("Capacity must be positive and empty weight non-negative.");
        }
        this.id = id;
        this.name = name;
        this.dimensions = dimensions;
        this.maxCapacityL = maxCapacityL;
        this.emptyWeightKg = emptyWeightKg;
    }

    public abstract String getCategory();

    public abstract boolean isCabinBag();

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Dimensions getDimensions() {
        return dimensions;
    }

    public double getMaxCapacityL() {
        return maxCapacityL;
    }

    public double getEmptyWeightKg() {
        return emptyWeightKg;
    }

    public List<PackableItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void addItem(PackableItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null.");
        }
        items.add(item);
    }

    public Optional<PackableItem> removeItemById(String itemId) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId().equals(itemId)) {
                return Optional.of(items.remove(i));
            }
        }
        return Optional.empty();
    }

    public Optional<PackableItem> findItemById(String itemId) {
        return items.stream().filter(i -> i.getId().equals(itemId)).findFirst();
    }

    public double getUsedVolumeL() {
        double sum = items.stream().mapToDouble(PackableItem::getVolumeL).sum();
        return Math.round(sum * 100.0) / 100.0;
    }

    public double getItemsWeightKg() {
        double sum = items.stream().mapToDouble(PackableItem::getWeightKg).sum();
        return Math.round(sum * 100.0) / 100.0;
    }

    public double getTotalWeightKg() {
        return Math.round((emptyWeightKg + getItemsWeightKg()) * 100.0) / 100.0;
    }

    public double getFillPercentage() {
        return Math.round((getUsedVolumeL() / maxCapacityL) * 1000.0) / 10.0;
    }

    public boolean isOverflowing() {
        return getUsedVolumeL() > maxCapacityL;
    }

    public String getCapacityStatus() {
        double pct = getFillPercentage();
        if (pct > 100.0) {
            return "OVERFLOW";
        } else if (pct >= 85.0) {
            return "TIGHT";
        }
        return "SAFE";
    }
}
