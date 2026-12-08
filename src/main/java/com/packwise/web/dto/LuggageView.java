package com.packwise.web.dto;

import com.packwise.model.CapacityStatus;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
import com.packwise.policy.AirlinePolicy;

import java.util.List;

/**
 * Read-only snapshot of one bag, with the figures the GUI draws (fill bar, weight bar, status).
 */
public record LuggageView(String id, String name, String category, boolean cabinBag, String dimensions,
                          double maxCapacityL, double usedVolumeL, double fillPercentage,
                          CapacityStatus capacityStatus, boolean overflowing, double emptyWeightKg,
                          double totalWeightKg, double airlineWeightLimitKg, List<PackableItem> items) {

    public static LuggageView from(Luggage bag, AirlinePolicy policy) {
        return new LuggageView(
                bag.getId(),
                bag.getName(),
                bag.getCategory(),
                bag.isCabinBag(),
                bag.getDimensions().formatted(),
                bag.getMaxCapacityL(),
                bag.getUsedVolumeL(),
                bag.getFillPercentage(),
                bag.getCapacityStatus(),
                bag.isOverflowing(),
                bag.getEmptyWeightKg(),
                bag.getTotalWeightKg(),
                bag.getAllowance(policy).getMaxWeightKg(),
                bag.getItems()
        );
    }
}
