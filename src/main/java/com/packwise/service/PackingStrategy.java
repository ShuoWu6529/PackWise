package com.packwise.service;

import com.packwise.model.Destination;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.TripPurpose;

import java.util.List;

/**
 * Strategy interface for generating a starter packing list based on trip context.
 */
public interface PackingStrategy {
    List<PackableItem> generateStarterList(Destination destination, Season season, int durationDays,
                                           List<DataRepository.ItemTemplate> catalog);

    static PackingStrategy forPurpose(TripPurpose purpose) {
        return switch (purpose) {
            case BUSINESS -> new BusinessPackingStrategy();
            case LEISURE -> new LeisurePackingStrategy();
            case OUTDOOR -> new OutdoorPackingStrategy();
        };
    }
}
