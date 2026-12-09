package com.packwise.model;

import com.packwise.policy.AirlinePolicy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Aggregate root holding the user's trip configuration, airline tier policy,
 * unpacked starter items, and active luggage containers.
 */
public class Trip {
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
        if (durationDays < 1 || durationDays > 60) {
            throw new IllegalArgumentException("Duration must be between 1 and 60 days.");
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

    public void addUnpackedItem(PackableItem item) {
        unpackedItems.add(item);
    }

    public void addLuggage(Luggage luggage) {
        luggageContainers.add(luggage);
    }

    public Optional<Luggage> removeLuggageById(String luggageId) {
        for (int i = 0; i < luggageContainers.size(); i++) {
            if (luggageContainers.get(i).getId().equals(luggageId)) {
                return Optional.of(luggageContainers.remove(i));
            }
        }
        return Optional.empty();
    }

    public Optional<Luggage> findLuggageById(String luggageId) {
        return luggageContainers.stream().filter(l -> l.getId().equals(luggageId)).findFirst();
    }

    public Optional<PackableItem> removeUnpackedItemById(String itemId) {
        for (int i = 0; i < unpackedItems.size(); i++) {
            if (unpackedItems.get(i).getId().equals(itemId)) {
                return Optional.of(unpackedItems.remove(i));
            }
        }
        return Optional.empty();
    }

    public Optional<PackableItem> findItemAnywhere(String itemId) {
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

    public boolean removeItemAnywhere(String itemId) {
        if (removeUnpackedItemById(itemId).isPresent()) {
            return true;
        }
        for (Luggage bag : luggageContainers) {
            if (bag.removeItemById(itemId).isPresent()) {
                return true;
            }
        }
        return false;
    }

    public List<PackableItem> getAllItems() {
        List<PackableItem> all = new ArrayList<>(unpackedItems);
        for (Luggage bag : luggageContainers) {
            all.addAll(bag.getItems());
        }
        return all;
    }

    public double getTotalItemsVolumeL() {
        double sum = getAllItems().stream().mapToDouble(PackableItem::getVolumeL).sum();
        return Math.round(sum * 100.0) / 100.0;
    }

    public double getTotalItemsWeightKg() {
        double sum = getAllItems().stream().mapToDouble(PackableItem::getWeightKg).sum();
        return Math.round(sum * 100.0) / 100.0;
    }
}
