package com.packwise.model;

import com.packwise.policy.AirlinePolicy;
import com.packwise.policy.BaggageAllowance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Abstract base class for all luggage containers.
 * Composed of Dimensions; aggregates the PackableItems currently packed inside it.
 * Each subclass states its own category, whether it travels in the cabin, and which
 * airline allowance applies to it, so no other class needs to switch on the bag type.
 */
public abstract class Luggage {
    public static final double TIGHT_THRESHOLD_PERCENT = 85.0;
    public static final double FULL_PERCENT = 100.0;

    private final String id;
    private final String name;
    private final Dimensions dimensions;
    private final double maxCapacityL;
    private final double emptyWeightKg;
    private final List<PackableItem> items = new ArrayList<>();

    protected Luggage(String id, String name, Dimensions dimensions, double maxCapacityL, double emptyWeightKg) {
        if (id == null || id.isBlank() || name == null || name.isBlank() || dimensions == null) {
            throw new IllegalArgumentException("Luggage needs an id, a name and dimensions.");
        }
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

    /** Returns the part of the airline policy that applies to this kind of bag. */
    public abstract BaggageAllowance getAllowance(AirlinePolicy policy);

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

    public boolean isEmpty() {
        return items.isEmpty();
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
        return round2(sum);
    }

    public double getItemsWeightKg() {
        double sum = items.stream().mapToDouble(PackableItem::getWeightKg).sum();
        return round2(sum);
    }

    public double getTotalWeightKg() {
        return round2(emptyWeightKg + getItemsWeightKg());
    }

    public double getFillPercentage() {
        return Math.round((getUsedVolumeL() / maxCapacityL) * 1000.0) / 10.0;
    }

    public boolean isOverflowing() {
        return getUsedVolumeL() > maxCapacityL;
    }

    public CapacityStatus getCapacityStatus() {
        double pct = getFillPercentage();
        if (pct > FULL_PERCENT) {
            return CapacityStatus.OVERFLOW;
        }
        if (pct >= TIGHT_THRESHOLD_PERCENT) {
            return CapacityStatus.TIGHT;
        }
        return CapacityStatus.SAFE;
    }

    /** " #2", " #3", ... for the second and later bag of a kind; nothing for the first. */
    protected static String numberSuffix(int number) {
        return number > 1 ? " #" + number : "";
    }

    protected static int requirePositive(int number) {
        if (number < 1) {
            throw new IllegalArgumentException("Bag number must be 1 or more.");
        }
        return number;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
