package com.packwise.service;

import com.packwise.model.Destination;
import com.packwise.model.PackableItem;
import com.packwise.model.Season;
import com.packwise.model.TripPurpose;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared filtering logic for concrete PackingStrategy implementations.
 */
public abstract class AbstractPackingStrategy implements PackingStrategy {

    protected abstract TripPurpose targetPurpose();

    @Override
    public List<PackableItem> generateStarterList(Destination destination, Season season, int durationDays,
                                                  List<DataRepository.ItemTemplate> catalog) {
        List<PackableItem> result = new ArrayList<>();
        String seasonName = season.name();
        String purposeName = targetPurpose().name();

        for (DataRepository.ItemTemplate template : catalog) {
            boolean matchesSeason = template.seasons.contains("ALL") || template.seasons.contains(seasonName);
            boolean matchesPurpose = template.purposes.contains("ALL") || template.purposes.contains(purposeName);
            if (matchesSeason && matchesPurpose) {
                result.add(template.toPackableItem(durationDays));
            }
        }
        addPurposeSpecificExtras(destination, season, durationDays, result);
        return result;
    }

    protected void addPurposeSpecificExtras(Destination destination, Season season, int durationDays,
                                            List<PackableItem> items) {
        // Hook for subclasses
    }
}
