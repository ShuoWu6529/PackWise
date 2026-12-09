package com.packwise.web.dto;

import com.packwise.model.Destination;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.Trip;
import com.packwise.model.TripPurpose;
import com.packwise.policy.AirlinePolicy;

import java.util.ArrayList;
import java.util.List;

/**
 * Read-only snapshot of the active trip for the GUI.
 */
public record TripView(Destination destination, Season season, TripPurpose purpose, int durationDays,
                       AirlinePolicy airlinePolicy, boolean aboveAllowedAmount,
                       double totalItemsVolumeL, double totalItemsWeightKg,
                       List<PackableItem> unpackedItems, List<LuggageView> luggageContainers) {

    public static TripView from(Trip trip) {
        List<LuggageView> bags = new ArrayList<>();
        for (Luggage bag : trip.getLuggageContainers()) {
            bags.add(LuggageView.from(bag, trip.getAirlinePolicy()));
        }
        return new TripView(
                trip.getDestination(),
                trip.getSeason(),
                trip.getPurpose(),
                trip.getDurationDays(),
                trip.getAirlinePolicy(),
                trip.exceedsBaggageAllowance(),
                trip.getTotalItemsVolumeL(),
                trip.getTotalItemsWeightKg(),
                trip.getUnpackedItems(),
                bags
        );
    }
}
