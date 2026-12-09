package com.packwise.persistence;

import com.packwise.model.Destination;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.Trip;
import com.packwise.model.TripPurpose;
import com.packwise.policy.AirlinePolicyFactory;
import com.packwise.service.CatalogRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Saved form of a whole Trip. Reference data (destination, airline tier) is stored by code
 * and looked up again on load, so only the traveler's own choices and items are saved.
 */
public record TripSnapshot(String destinationCode, Season season, TripPurpose purpose, int durationDays,
                           String airlineTier, List<ItemSnapshot> unpackedItems,
                           List<LuggageSnapshot> luggage) {

    public static TripSnapshot from(Trip trip) {
        List<ItemSnapshot> unpacked = new ArrayList<>();
        for (PackableItem item : trip.getUnpackedItems()) {
            unpacked.add(ItemSnapshot.from(item));
        }
        List<LuggageSnapshot> bags = new ArrayList<>();
        for (Luggage bag : trip.getLuggageContainers()) {
            bags.add(LuggageSnapshot.from(bag));
        }
        return new TripSnapshot(trip.getDestination().getCode(), trip.getSeason(), trip.getPurpose(),
                trip.getDurationDays(), trip.getAirlinePolicy().getTierCode(), unpacked, bags);
    }

    /** Rebuilds the Trip; throws IllegalArgumentException if the saved data no longer fits the catalog. */
    public Trip toTrip(CatalogRepository catalog) {
        Destination destination = catalog.findDestinationByCode(destinationCode)
                .orElseThrow(() -> new IllegalArgumentException("Saved destination no longer exists: " + destinationCode));
        Trip trip = new Trip(destination, season, purpose, durationDays, AirlinePolicyFactory.fromCode(airlineTier));
        if (luggage != null) {
            for (LuggageSnapshot bag : luggage) {
                trip.addLuggage(bag.toLuggage());
            }
        }
        if (unpackedItems != null) {
            for (ItemSnapshot item : unpackedItems) {
                trip.addUnpackedItem(item.toItem());
            }
        }
        return trip;
    }
}
