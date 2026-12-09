package com.packwise.policy;

import com.packwise.model.Luggage;
import com.packwise.model.Trip;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Validates luggage counts (always on, even when extra bags are empty), external dimensions
 * and total packed weights against the trip's AirlinePolicy.
 * Each bag supplies its own BaggageAllowance (polymorphism), so a new kind of luggage needs no change here.
 */
public class AirlineLimitRule implements ComplianceRule {

    @Override
    public List<ComplianceFinding> evaluate(Trip trip) {
        List<ComplianceFinding> findings = new ArrayList<>();
        AirlinePolicy policy = trip.getAirlinePolicy();

        for (Luggage bag : trip.getLuggageContainers()) {
            if (!bag.isEmpty()) {
                checkBagLimits(bag, bag.getAllowance(policy), policy, findings);
            }
        }
        checkBagCounts(trip, policy, findings);
        return findings;
    }

    private void checkBagLimits(Luggage bag, BaggageAllowance allowance, AirlinePolicy policy,
                                List<ComplianceFinding> findings) {
        if (!bag.getDimensions().fitsWithin(allowance.getMaxDimensions())) {
            findings.add(new ComplianceFinding(
                    ComplianceSeverity.ERROR,
                    "Airline Dimensions",
                    bag.getId(),
                    null,
                    bag.getName() + " (" + bag.getDimensions().formatted() + ") exceeds "
                            + policy.getTierName() + " limit of " + allowance.getMaxDimensions().formatted() + "."
            ));
        }
        if (bag.getTotalWeightKg() > allowance.getMaxWeightKg()) {
            findings.add(new ComplianceFinding(
                    ComplianceSeverity.ERROR,
                    "Airline Weight",
                    bag.getId(),
                    null,
                    String.format("%s weighs %.2f kg (including empty bag), exceeding %s limit of %.1f kg.",
                            bag.getName(), bag.getTotalWeightKg(), policy.getTierName(), allowance.getMaxWeightKg())
            ));
        }
    }

    /** One combined warning listing every kind of bag the traveler has more of than the tier includes. */
    private void checkBagCounts(Trip trip, AirlinePolicy policy, List<ComplianceFinding> findings) {
        List<String> overages = new ArrayList<>();
        for (Map.Entry<BaggageAllowance, Integer> entry : trip.countBagsPerAllowance().entrySet()) {
            BaggageAllowance allowance = entry.getKey();
            if (entry.getValue() > allowance.getMaxCount()) {
                overages.add(allowance.getBagType() + ": " + entry.getValue() + "/" + allowance.getMaxCount());
            }
        }
        if (overages.isEmpty()) {
            return;
        }
        findings.add(new ComplianceFinding(
                ComplianceSeverity.WARNING,
                "Extra Luggage Warning",
                null,
                null,
                "You are carrying above the normally allowed amount for " + policy.getTierName()
                        + " (" + String.join(", ", overages) + "). Extra baggage fees may apply."
        ));
    }
}
