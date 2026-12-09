package com.packwise.service;

import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.PackableItem;
import com.packwise.model.Trip;
import com.packwise.model.TripPurpose;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Observer that dynamically computes luggage type/capacity recommendations and contextual travel tips.
 */
public class TipsEngine implements TripObserver {
    private String recommendedBagType = "Carry-On (35L+)";
    private List<String> recommendedFeatures = new ArrayList<>();
    private List<String> dynamicTips = new ArrayList<>();

    @Override
    public void onTripUpdated(Trip trip) {
        double totalVol = trip.getTotalItemsVolumeL();
        int minCapacity = (int) Math.ceil(totalVol * 1.15);
        Destination dest = trip.getDestination();

        if (totalVol <= 14.0) {
            recommendedBagType = "Personal Item / Daypack (" + Math.max(16, minCapacity) + "L+)";
        } else if (totalVol <= 34.0) {
            recommendedBagType = "Carry-On (" + Math.max(35, minCapacity) + "L+)";
        } else {
            recommendedBagType = "Checked Suitcase (" + Math.max(55, minCapacity) + "L+) + Personal Item";
        }

        List<String> features = new ArrayList<>();
        List<String> tips = new ArrayList<>();

        if (totalVol > 16.0) {
            tips.add(String.format("A 16L personal backpack won't fit your %.1f L packing list — plan for at least a %s.",
                    totalVol, recommendedBagType));
        }

        // Seasonal packing reminder
        switch (trip.getSeason()) {
            case WINTER -> tips.add("In the winter, pack dense, insulated clothing and thermal layers.");
            case SPRING -> tips.add("In the spring, pack light layers and rain protection for unpredictable weather.");
            case SUMMER -> tips.add("In the summer, pack breathable, lightweight fabrics and sun protection.");
            case FALL -> tips.add("In the fall, pack versatile mid-weight layers for cool mornings and evenings.");
        }

        if (dest.isRainyIn(trip.getSeason()) || trip.getPurpose() == TripPurpose.OUTDOOR) {
            features.add("Waterproof / Weather-Resistant Shell");
            tips.add("Look for a waterproof or weather-resistant bag for " + dest.getName() + " in " + trip.getSeason() + ".");
        }

        boolean hasFragile = trip.getAllItems().stream().anyMatch(i -> i.hasTag(ItemTag.FRAGILE));
        if (hasFragile) {
            features.add("Hard-Shell / Padded Protection");
            tips.add("You have fragile items packed — a hard-shell suitcase or padded tech sleeve is recommended.");
        }

        boolean hasBattery = trip.getAllItems().stream().anyMatch(i -> i.hasTag(ItemTag.LITHIUM_BATTERY));
        if (hasBattery) {
            features.add("Quick-Access Cabin Tech Pocket");
            tips.add("Power banks must be under 27,000 mAh (100 Wh) and packed in your carry-on or personal item.");
        }

        if (trip.getPurpose() == TripPurpose.BUSINESS) {
            features.add("4-Wheel Spinner & Wrinkle-Free Divider");
        } else if (trip.getPurpose() == TripPurpose.OUTDOOR) {
            features.add("Ergonomic Backpack Straps / Compression Straps");
        }

        if (dest.getAdvisoryTip() != null && !dest.getAdvisoryTip().isBlank()) {
            tips.add(dest.getAdvisoryTip());
        }

        tips.add("No meat products allowed without declaration (" + dest.getName() + "): " + dest.getCustomsSummary());

        this.recommendedFeatures = features;
        this.dynamicTips = tips;
    }

    public String getRecommendedBagType() {
        return recommendedBagType;
    }

    public List<String> getRecommendedFeatures() {
        return Collections.unmodifiableList(recommendedFeatures);
    }

    public List<String> getDynamicTips() {
        return Collections.unmodifiableList(dynamicTips);
    }
}
