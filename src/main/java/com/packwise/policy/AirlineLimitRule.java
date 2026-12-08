package com.packwise.policy;

import com.packwise.model.Luggage;
import com.packwise.model.Trip;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Validates luggage counts, external dimensions and total packed weights against the trip's AirlinePolicy.
 * Each bag supplies its own BaggageAllowance (polymorphism), so a new kind of luggage needs no change here.
 */
public class AirlineLimitRule implements ComplianceRule {

    @Override
    public List<ComplianceFinding> evaluate(Trip trip) {
        List<ComplianceFinding> findings = new ArrayList<>();
        AirlinePolicy policy = trip.getAirlinePolicy();
        Map<BaggageAllowance, Integer> packedBagsPerAllowance = new LinkedHashMap<>();

        for (Luggage bag : trip.getLuggageContainers()) {
            if (bag.isEmpty()) {
                continue;
            }
            BaggageAllowance allowance = bag.getAllowance(policy);
            checkBagLimits(bag, allowance, policy, findings);
            packedBagsPerAllowance.merge(allowance, 1, Integer::sum);
        }

        for (Map.Entry<BaggageAllowance, Integer> entry : packedBagsPerAllowance.entrySet()) {
            checkBagCount(entry.getKey(), entry.getValue(), policy, findings);
        }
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

    private void checkBagCount(BaggageAllowance allowance, int packedCount, AirlinePolicy policy,
                               List<ComplianceFinding> findings) {
        if (packedCount <= allowance.getMaxCount()) {
            return;
        }
        findings.add(new ComplianceFinding(
                ComplianceSeverity.WARNING,
                "Airline Allowance",
                null,
                null,
                policy.getTierName() + " includes " + allowance.getMaxCount() + " " + allowance.getBagType()
                        + "(s); packing " + packedCount + " may incur extra baggage fees."
        ));
    }
}
