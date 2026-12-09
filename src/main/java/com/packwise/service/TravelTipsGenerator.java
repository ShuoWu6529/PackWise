package com.packwise.service;

import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.Trip;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Observer that writes short travel tips for the current trip:
 * packing volume, weather, fragile items, and destination / customs advice.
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
        if (trip.needsWeatherProtection()) {
            newTips.add("Look for a waterproof or weather-resistant bag for " + destination.getName()
                    + " in " + trip.getSeason() + ".");
        }
        if (trip.containsItemTagged(ItemTag.FRAGILE)) {
            newTips.add("You have fragile items packed — a hard-shell suitcase or padded tech sleeve is recommended.");
        }
        if (destination.getAdvisoryTip() != null && !destination.getAdvisoryTip().isBlank()) {
            newTips.add(destination.getAdvisoryTip());
        }
        newTips.add("Customs note (" + destination.getName() + "): " + destination.getCustomsSummary());

        this.tips = newTips;
    }

    @Override
    public List<String> getTips() {
        return Collections.unmodifiableList(tips);
    }
}
