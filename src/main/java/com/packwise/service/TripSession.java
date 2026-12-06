package com.packwise.service;

import com.packwise.model.CarryOn;
import com.packwise.model.CheckedBag;
import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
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
        createTrip("JP", Season.WINTER, TripPurpose.BUSINESS, 5, "STANDARD");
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

        // Provide the 3 preset luggage containers for interactive packing
        trip.addLuggage(PersonalItem.createDefault("personal-1"));
        trip.addLuggage(CarryOn.createDefault("carryon-1"));
        trip.addLuggage(CheckedBag.createDefault("checked-1"));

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

    public PackableItem addCustomItem(String name, String category, double weightKg, double volumeL,
                                      int liquidMl, Set<ItemTag> tags, String targetBagId) {
        PackableItem item = new PackableItem(name, category, weightKg, volumeL, liquidMl, tags);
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
        PackableItem item = currentTrip.findItemAnywhere(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Item not found: " + itemId));
        item.setWeightKg(weightKg);
        item.setVolumeL(volumeL);
        if (liquidMl != null) {
            item.setLiquidMl(liquidMl);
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
