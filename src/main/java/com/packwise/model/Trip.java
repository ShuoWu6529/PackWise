package com.packwise.model;

import com.packwise.policy.AirlinePolicy;
import com.packwise.policy.BaggageAllowance;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Aggregate root holding the user's trip configuration, airline tier policy,
 * the unpacked "to pack" list, and the luggage containers.
 * All changes to where an item lives go through this class, so the item lists are never
 * edited from outside (encapsulation).
 */
public class Trip {
    /** Container id the GUI uses for the "To pack" list. */
    public static final String UNPACKED_ID = "UNPACKED";
    public static final int MIN_DURATION_DAYS = 1;
    public static final int MAX_DURATION_DAYS = 60;

    private final Destination destination;
    private final Season season;
    private final TripPurpose purpose;
    private final int durationDays;
    private final AirlinePolicy airlinePolicy;
    private final List<PackableItem> unpackedItems = new ArrayList<>();
    private final List<Luggage> luggageContainers = new ArrayList<>();

    public Trip(Destination destination, Season season, TripPurpose purpose,
                int durationDays, AirlinePolicy airlinePolicy) {
        if (destination == null || season == null || purpose == null || airlinePolicy == null) {
            throw new IllegalArgumentException("Trip parameters cannot be null.");
        }
        if (durationDays < MIN_DURATION_DAYS || durationDays > MAX_DURATION_DAYS) {
            throw new IllegalArgumentException(
                    "Duration must be between " + MIN_DURATION_DAYS + " and " + MAX_DURATION_DAYS + " days.");
        }
        this.destination = destination;
        this.season = season;
        this.purpose = purpose;
        this.durationDays = durationDays;
        this.airlinePolicy = airlinePolicy;
    }

    public Destination getDestination() {
        return destination;
    }

    public Season getSeason() {
        return season;
    }

    public TripPurpose getPurpose() {
        return purpose;
    }

    public int getDurationDays() {
        return durationDays;
    }

    public AirlinePolicy getAirlinePolicy() {
        return airlinePolicy;
    }

    public List<PackableItem> getUnpackedItems() {
        return Collections.unmodifiableList(unpackedItems);
    }

    public List<Luggage> getLuggageContainers() {
        return Collections.unmodifiableList(luggageContainers);
    }

    public void addLuggage(Luggage luggage) {
        if (luggage == null) {
            throw new IllegalArgumentException("Luggage cannot be null.");
        }
        if (findLuggageById(luggage.getId()).isPresent()) {
            throw new IllegalArgumentException("A bag with id " + luggage.getId() + " already exists.");
        }
        luggageContainers.add(luggage);
    }

    public void addUnpackedItem(PackableItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null.");
        }
        unpackedItems.add(item);
    }

    /**
     * Puts an item into the given container: the "To pack" list when the id is blank or
     * UNPACKED, otherwise the bag with that id.
     */
    public void addItem(PackableItem item, String containerId) {
        if (isUnpackedList(containerId)) {
            addUnpackedItem(item);
        } else {
            getLuggageOrThrow(containerId).addItem(item);
        }
    }

    /** Adds the next preset bag of a category (personal-2, carryon-3, ...) and returns it. */
    public Luggage addNewLuggage(String category) {
        int number = 1;
        while (findLuggageById(LuggageFactory.idFor(category, number)).isPresent()) {
            number++;
        }
        Luggage bag = LuggageFactory.create(category, number);
        addLuggage(bag);
        return bag;
    }

    /** Removes a bag; anything packed in it goes back to the "To pack" list. */
    public Optional<Luggage> removeLuggage(String luggageId) {
        Optional<Luggage> found = findLuggageById(luggageId);
        found.ifPresent(bag -> {
            luggageContainers.remove(bag);
            for (PackableItem item : bag.getItems()) {
                unpackedItems.add(item);
            }
        });
        return found;
    }

    public Optional<Luggage> findLuggageById(String luggageId) {
        return luggageContainers.stream().filter(l -> l.getId().equals(luggageId)).findFirst();
    }

    /** Finds an item wherever it is: the "To pack" list or any bag. */
    public Optional<PackableItem> findItem(String itemId) {
        Optional<PackableItem> unpacked = unpackedItems.stream()
                .filter(i -> i.getId().equals(itemId)).findFirst();
        if (unpacked.isPresent()) {
            return unpacked;
        }
        for (Luggage bag : luggageContainers) {
            Optional<PackableItem> found = bag.findItemById(itemId);
            if (found.isPresent()) {
                return found;
            }
        }
        return Optional.empty();
    }

    /** Removes an item from wherever it is and returns it, or empty if no such item exists. */
    public Optional<PackableItem> removeItem(String itemId) {
        Optional<PackableItem> removed = removeUnpackedItemById(itemId);
        if (removed.isPresent()) {
            return removed;
        }
        for (Luggage bag : luggageContainers) {
            removed = bag.removeItemById(itemId);
            if (removed.isPresent()) {
                return removed;
            }
        }
        return Optional.empty();
    }

    /**
     * Moves an item to another container. The target is checked before anything is removed,
     * so an unknown target never loses the item.
     */
    public void moveItem(String itemId, String targetContainerId) {
        if (!isUnpackedList(targetContainerId)) {
            getLuggageOrThrow(targetContainerId);
        }
        PackableItem item = removeItem(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
        addItem(item, targetContainerId);
    }

    public List<PackableItem> getAllItems() {
        List<PackableItem> all = new ArrayList<>(unpackedItems);
        for (Luggage bag : luggageContainers) {
            all.addAll(bag.getItems());
        }
        return all;
    }

    /** How many bags the trip has per airline allowance, empty bags included, in bag order. */
    public Map<BaggageAllowance, Integer> countBagsPerAllowance() {
        Map<BaggageAllowance, Integer> counts = new LinkedHashMap<>();
        for (Luggage bag : luggageContainers) {
            counts.merge(bag.getAllowance(airlinePolicy), 1, Integer::sum);
        }
        return counts;
    }

    /** True when the trip has more bags of any kind than the airline tier normally includes. */
    public boolean exceedsBaggageAllowance() {
        return countBagsPerAllowance().entrySet().stream()
                .anyMatch(entry -> entry.getValue() > entry.getKey().getMaxCount());
    }

    /** True when any item, packed or not, carries the given tag. */
    public boolean containsItemTagged(ItemTag tag) {
        return getAllItems().stream().anyMatch(item -> item.hasTag(tag));
    }

    /** True when the bags will face rain at the destination or an outdoor trip. */
    public boolean needsWeatherProtection() {
        return destination.isRainyIn(season) || purpose.isWeatherExposed();
    }

    public double getTotalItemsVolumeL() {
        double sum = getAllItems().stream().mapToDouble(PackableItem::getVolumeL).sum();
        return Math.round(sum * 100.0) / 100.0;
    }

    public double getTotalItemsWeightKg() {
        double sum = getAllItems().stream().mapToDouble(PackableItem::getWeightKg).sum();
        return Math.round(sum * 100.0) / 100.0;
    }

    private Optional<PackableItem> removeUnpackedItemById(String itemId) {
        for (int i = 0; i < unpackedItems.size(); i++) {
            if (unpackedItems.get(i).getId().equals(itemId)) {
                return Optional.of(unpackedItems.remove(i));
            }
        }
        return Optional.empty();
    }

    private Luggage getLuggageOrThrow(String luggageId) {
        return findLuggageById(luggageId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown bag: " + luggageId));
    }

    private static boolean isUnpackedList(String containerId) {
        return containerId == null || containerId.isBlank() || UNPACKED_ID.equalsIgnoreCase(containerId);
    }
}
