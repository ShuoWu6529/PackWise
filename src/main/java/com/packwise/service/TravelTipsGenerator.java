package com.packwise.service;

import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.Trip;
import com.packwise.policy.SecurityRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Observer that writes short travel tips for the current trip:
 * packing volume, season, weather, fragile items, batteries, and destination / customs advice.
 */
public class TravelTipsGenerator implements TripObserver, TipProvider {
    /** Volume of the default personal backpack, used for the "won't fit" tip. */
    public static final double PERSONAL_BACKPACK_L = 16.0;

    private List<String> tips = new ArrayList<>();

    @Override
    public void onTripUpdated(Trip trip) {
        List<String> newTips = new ArrayList<>();
        Destination destination = trip.getDestination();
        double totalVolumeL = trip.getTotalItemsVolumeL();

        if (totalVolumeL > PERSONAL_BACKPACK_L) {
            newTips.add(String.format(
                    "A 16L personal backpack won't fit your %.1f L packing list — see the recommended luggage for a bigger bag.",
                    totalVolumeL));
        }
        newTips.add(trip.getSeason().getPackingTip());
        if (trip.needsWeatherProtection()) {
            newTips.add("Look for a waterproof or weather-resistant bag for " + destination.getName()
                    + " in " + trip.getSeason() + ".");
        }
        if (trip.containsItemTagged(ItemTag.FRAGILE)) {
            newTips.add("You have fragile items packed — a hard-shell suitcase or padded tech sleeve is recommended.");
        }
        if (trip.containsItemTagged(ItemTag.LITHIUM_BATTERY)) {
            newTips.add(String.format("Power banks must be under %,d mAh (100 Wh) and packed in your carry-on or personal item.",
                    SecurityRule.MAX_BATTERY_MAH));
        }
        if (destination.getAdvisoryTip() != null && !destination.getAdvisoryTip().isBlank()) {
            newTips.add(destination.getAdvisoryTip());
        }
        newTips.add("No meat products allowed without declaration (" + destination.getName() + "): "
                + destination.getCustomsSummary());

        this.tips = newTips;
    }

    @Override
    public List<String> getTips() {
        return Collections.unmodifiableList(tips);
    }
}
