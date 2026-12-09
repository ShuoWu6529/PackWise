package com.packwise.service;

import com.packwise.model.BatteryItem;
import com.packwise.model.CarryOn;
import com.packwise.model.CheckedBag;
import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
import com.packwise.model.PackableItemFactory;
import com.packwise.model.PersonalItem;
import com.packwise.model.Season;
import com.packwise.model.Trip;
import com.packwise.model.TripPurpose;
import com.packwise.policy.AirlineLimitRule;
import com.packwise.policy.AirlinePolicy;
import com.packwise.policy.AirlinePolicyFactory;
import com.packwise.policy.ComplianceFinding;
import com.packwise.policy.CustomsProhibitionRule;
import com.packwise.policy.SecurityRule;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Subject/Coordinator in the Observer pattern.
 * Manages the active Trip, mutates items/bags, and notifies all TripObservers on every state change.
 */
public class TripSession {
    private final DataRepository repository;
    private final List<TripObserver> observers = new ArrayList<>();
    private final CapacityObserver capacityObserver;
    private final ComplianceObserver complianceObserver;
    private final TipsEngine tipsEngine;
    private Trip currentTrip;

    public TripSession(DataRepository repository) {
        this.repository = repository;
        this.capacityObserver = new CapacityObserver();
        this.complianceObserver = new ComplianceObserver(List.of(
                new AirlineLimitRule(),
                new SecurityRule(),
                new CustomsProhibitionRule()
        ));
        this.tipsEngine = new TipsEngine();

        registerObserver(capacityObserver);
        registerObserver(complianceObserver);
        registerObserver(tipsEngine);

        // Initialize a sensible default trip so the UI opens ready to explore
        createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "NORMAL");
    }

    public void registerObserver(TripObserver observer) {
        observers.add(observer);
    }

    private void notifyObservers() {
        if (currentTrip == null) {
            return;
        }
        for (TripObserver observer : observers) {
            observer.onTripUpdated(currentTrip);
        }
    }

    public Trip createTrip(String destinationCode, Season season, TripPurpose purpose,
                           int durationDays, String airlineTierCode) {
        Destination dest = repository.findDestinationByCode(destinationCode)
                .orElseThrow(() -> new IllegalArgumentException("Unknown destination: " + destinationCode));
        AirlinePolicy policy = AirlinePolicyFactory.fromCode(airlineTierCode);

        Trip trip = new Trip(dest, season, purpose, durationDays, policy);

        // Initialize the luggage containers normally included with the selected airline tier
        for (int i = 1; i <= policy.getMaxPersonalItems(); i++) {
            trip.addLuggage(createBagByCategory("PERSONAL_ITEM", i));
        }
        for (int i = 1; i <= policy.getMaxCarryOns(); i++) {
            trip.addLuggage(createBagByCategory("CARRY_ON", i));
        }
        for (int i = 1; i <= policy.getMaxCheckedBags(); i++) {
            trip.addLuggage(createBagByCategory("CHECKED_BAG", i));
        }

        // Generate starter packing list via Strategy pattern
        PackingStrategy strategy = PackingStrategy.forPurpose(purpose);
        List<PackableItem> starterItems = strategy.generateStarterList(
                dest, season, durationDays, repository.getItemTemplates()
        );
        for (PackableItem item : starterItems) {
            trip.addUnpackedItem(item);
        }

        this.currentTrip = trip;
        notifyObservers();
        return trip;
    }

    public Luggage addExtraLuggage(String category) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("Luggage category is required.");
        }
        String normalized = category.trim().toUpperCase();
        int nextIndex = 1;
        for (Luggage existing : currentTrip.getLuggageContainers()) {
            if (existing.getCategory().equals(normalized)) {
                nextIndex++;
            }
        }
        Luggage extra = createBagByCategory(normalized, nextIndex);
        currentTrip.addLuggage(extra);
        notifyObservers();
        return extra;
    }

    public void removeLuggage(String luggageId) {
        Luggage removed = currentTrip.removeLuggageById(luggageId)
                .orElseThrow(() -> new IllegalArgumentException("Luggage not found: " + luggageId));
        for (PackableItem item : new ArrayList<>(removed.getItems())) {
            removed.removeItemById(item.getId());
            currentTrip.addUnpackedItem(item);
        }
        notifyObservers();
    }

    private Luggage createBagByCategory(String category, int index) {
        String suffix = index > 1 ? " #" + index : "";
        return switch (category) {
            case "PERSONAL_ITEM" -> new PersonalItem(
                    "personal-" + index + "-" + System.nanoTime() % 10000,
                    "Personal Backpack" + suffix + " (16L)",
                    new com.packwise.model.Dimensions(40, 30, 15), 16.0, 0.7);
            case "CARRY_ON" -> new CarryOn(
                    "carryon-" + index + "-" + System.nanoTime() % 10000,
                    "Carry-On Spinner" + suffix + " (38L)",
                    new com.packwise.model.Dimensions(55, 38, 23), 38.0, 2.8);
            case "CHECKED_BAG" -> new CheckedBag(
                    "checked-" + index + "-" + System.nanoTime() % 10000,
                    "Checked Suitcase" + suffix + " (72L)",
                    new com.packwise.model.Dimensions(75, 48, 30), 72.0, 4.2);
            default -> throw new IllegalArgumentException("Unknown luggage category: " + category);
        };
    }

    public PackableItem addCustomItem(String name, String category, double weightKg, double volumeL,
                                      int liquidMl, Set<ItemTag> tags, String targetBagId) {
        return addCustomItem("GENERAL", name, category, weightKg, volumeL, liquidMl, 0, tags, targetBagId);
    }

    public PackableItem addCustomItem(String itemType, String name, String category, double weightKg, double volumeL,
                                      int liquidMl, int batteryMah, Set<ItemTag> tags, String targetBagId) {
        PackableItem item = PackableItemFactory.create(itemType, name, category, weightKg, volumeL, liquidMl, batteryMah, tags);
        if (targetBagId == null || targetBagId.isBlank() || "UNPACKED".equalsIgnoreCase(targetBagId)) {
            currentTrip.addUnpackedItem(item);
        } else {
            Luggage bag = currentTrip.findLuggageById(targetBagId)
                    .orElseThrow(() -> new IllegalArgumentException("Unknown bag: " + targetBagId));
            bag.addItem(item);
        }
        notifyObservers();
        return item;
    }

    public void updateItemSizing(String itemId, double weightKg, double volumeL, Integer liquidMl) {
        updateItemSizing(itemId, weightKg, volumeL, liquidMl, null);
    }

    public void updateItemSizing(String itemId, double weightKg, double volumeL, Integer liquidMl, Integer batteryMah) {
        PackableItem item = currentTrip.findItemAnywhere(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
        item.setWeightKg(weightKg);
        item.setVolumeL(volumeL);
        if (liquidMl != null) {
            item.setLiquidMl(liquidMl);
        }
        if (batteryMah != null && item instanceof BatteryItem battery) {
            battery.setBatteryMah(batteryMah);
        }
        notifyObservers();
    }

    public void removeItem(String itemId) {
        if (!currentTrip.removeItemAnywhere(itemId)) {
            throw new IllegalArgumentException("Item not found: " + itemId);
        }
        notifyObservers();
    }

    public void moveItem(String itemId, String targetContainerId) {
        Optional<PackableItem> removed = currentTrip.removeUnpackedItemById(itemId);
        if (removed.isEmpty()) {
            for (Luggage bag : currentTrip.getLuggageContainers()) {
                removed = bag.removeItemById(itemId);
                if (removed.isPresent()) {
                    break;
                }
            }
        }
        PackableItem item = removed.orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));

        if (targetContainerId == null || targetContainerId.isBlank() || "UNPACKED".equalsIgnoreCase(targetContainerId)) {
            currentTrip.addUnpackedItem(item);
        } else {
            Luggage target = currentTrip.findLuggageById(targetContainerId)
                    .orElseThrow(() -> new IllegalArgumentException("Target bag not found: " + targetContainerId));
            target.addItem(item);
        }
        notifyObservers();
    }

    public Trip getCurrentTrip() {
        return currentTrip;
    }

    public List<ComplianceFinding> getAllFindings() {
        List<ComplianceFinding> all = new ArrayList<>();
        all.addAll(capacityObserver.getLatestFindings());
        all.addAll(complianceObserver.getLatestFindings());
        return all;
    }

    public TipsEngine getTipsEngine() {
        return tipsEngine;
    }

    public DataRepository getRepository() {
        return repository;
    }
}
