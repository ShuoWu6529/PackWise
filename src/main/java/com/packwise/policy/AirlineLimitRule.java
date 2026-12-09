package com.packwise.policy;

import com.packwise.model.Dimensions;
import com.packwise.model.Luggage;
import com.packwise.model.Trip;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates luggage counts (always-on, even if extra bags are empty), external dimensions,
 * and total packed weights against the Trip's AirlinePolicy.
 */
public class AirlineLimitRule implements ComplianceRule {

    public static boolean isAboveAllowedAmount(Trip trip) {
        AirlinePolicy policy = trip.getAirlinePolicy();
        int personalCount = 0;
        int carryOnCount = 0;
        int checkedCount = 0;

        for (Luggage bag : trip.getLuggageContainers()) {
            switch (bag.getCategory()) {
                case "PERSONAL_ITEM" -> personalCount++;
                case "CARRY_ON" -> carryOnCount++;
                case "CHECKED_BAG" -> checkedCount++;
                default -> { }
            }
        }

        return personalCount > policy.getMaxPersonalItems()
                || carryOnCount > policy.getMaxCarryOns()
                || checkedCount > policy.getMaxCheckedBags();
    }

    @Override
    public List<ComplianceFinding> evaluate(Trip trip) {
        List<ComplianceFinding> findings = new ArrayList<>();
        AirlinePolicy policy = trip.getAirlinePolicy();

        int personalCount = 0;
        int carryOnCount = 0;
        int checkedCount = 0;

        for (Luggage bag : trip.getLuggageContainers()) {
            switch (bag.getCategory()) {
                case "PERSONAL_ITEM" -> {
                    personalCount++;
                    checkBagLimits(bag, policy.getMaxPersonalItemDimensions(), policy.getMaxPersonalItemWeightKg(), policy, findings);
                }
                case "CARRY_ON" -> {
                    carryOnCount++;
                    checkBagLimits(bag, policy.getMaxCarryOnDimensions(), policy.getMaxCarryOnWeightKg(), policy, findings);
                }
                case "CHECKED_BAG" -> {
                    checkedCount++;
                    checkBagLimits(bag, policy.getMaxCheckedDimensions(), policy.getMaxCheckedWeightKg(), policy, findings);
                }
                default -> { }
            }
        }

        List<String> overages = new ArrayList<>();
        if (personalCount > policy.getMaxPersonalItems()) {
            overages.add("Personal Items: " + personalCount + "/" + policy.getMaxPersonalItems());
        }
        if (carryOnCount > policy.getMaxCarryOns()) {
            overages.add("Carry-Ons: " + carryOnCount + "/" + policy.getMaxCarryOns());
        }
        if (checkedCount > policy.getMaxCheckedBags()) {
            overages.add("Checked Bags: " + checkedCount + "/" + policy.getMaxCheckedBags());
        }

        if (!overages.isEmpty()) {
            findings.add(new ComplianceFinding(
                    ComplianceSeverity.WARNING,
                    "Extra Luggage Warning",
                    null,
                    null,
                    "You are carrying above the normally allowed amount for " + policy.getTierName()
                            + " (" + String.join(", ", overages) + "). Extra baggage fees may apply."
            ));
        }

        return findings;
    }

    private void checkBagLimits(Luggage bag, Dimensions maxDim, double maxWeightKg,
                                AirlinePolicy policy, List<ComplianceFinding> findings) {
        if (bag.getItems().isEmpty()) {
            return;
        }
        if (!bag.getDimensions().fitsWithin(maxDim)) {
            findings.add(new ComplianceFinding(
                    ComplianceSeverity.ERROR,
                    "Airline Dimensions",
                    bag.getId(),
                    null,
                    bag.getName() + " (" + bag.getDimensions().formatted() + ") exceeds "
                            + policy.getTierName() + " limit of " + maxDim.formatted() + "."
            ));
        }
        if (bag.getTotalWeightKg() > maxWeightKg) {
            findings.add(new ComplianceFinding(
                    ComplianceSeverity.ERROR,
                    "Airline Weight",
                    bag.getId(),
                    null,
                    String.format("%s weighs %.2f kg (including empty bag), exceeding %s limit of %.1f kg.",
                            bag.getName(), bag.getTotalWeightKg(), policy.getTierName(), maxWeightKg)
            ));
        }
    }
}
