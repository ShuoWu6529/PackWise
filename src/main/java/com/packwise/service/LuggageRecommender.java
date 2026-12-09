package com.packwise.service;

import com.packwise.model.ItemTag;
import com.packwise.model.Trip;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Observer that recommends a luggage type and size for the whole packing list,
 * plus the bag features the trip calls for.
 */
public class LuggageRecommender implements TripObserver, LuggageAdviceProvider {
    /** Lists up to this volume fit in a personal item / daypack. */
    public static final double PERSONAL_ITEM_MAX_L = 14.0;
    /** Lists up to this volume fit in a carry-on. */
    public static final double CARRY_ON_MAX_L = 34.0;
    /** Extra room recommended on top of the packed volume. */
    public static final double HEADROOM_FACTOR = 1.15;

    private String recommendedBagType = "Carry-On (35L+)";
    private List<String> recommendedFeatures = new ArrayList<>();

    @Override
    public void onTripUpdated(Trip trip) {
        this.recommendedBagType = chooseBagType(trip.getTotalItemsVolumeL());
        this.recommendedFeatures = chooseFeatures(trip);
    }

    @Override
    public String getRecommendedBagType() {
        return recommendedBagType;
    }

    @Override
    public List<String> getRecommendedFeatures() {
        return Collections.unmodifiableList(recommendedFeatures);
    }

    private String chooseBagType(double totalVolumeL) {
        int minCapacity = (int) Math.ceil(totalVolumeL * HEADROOM_FACTOR);
        if (totalVolumeL <= PERSONAL_ITEM_MAX_L) {
            return "Personal Item / Daypack (" + Math.max(16, minCapacity) + "L+)";
        }
        if (totalVolumeL <= CARRY_ON_MAX_L) {
            return "Carry-On (" + Math.max(35, minCapacity) + "L+)";
        }
        return "Checked Suitcase (" + Math.max(55, minCapacity) + "L+) + Personal Item";
    }

    private List<String> chooseFeatures(Trip trip) {
        List<String> features = new ArrayList<>();
        if (trip.needsWeatherProtection()) {
            features.add("Waterproof / Weather-Resistant Shell");
        }
        if (trip.containsItemTagged(ItemTag.FRAGILE)) {
            features.add("Hard-Shell / Padded Protection");
        }
        if (trip.containsItemTagged(ItemTag.LITHIUM_BATTERY)) {
            features.add("Quick-Access Cabin Tech Pocket");
        }
        trip.getPurpose().getLuggageFeature().ifPresent(features::add);
        return features;
    }
}
