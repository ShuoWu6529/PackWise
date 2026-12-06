package com.packwise.policy;

import com.packwise.model.Dimensions;
import com.packwise.model.Luggage;
import com.packwise.model.Trip;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates luggage counts, external dimensions, and total packed weights against the Trip's AirlinePolicy.
 */
public class AirlineLimitRule implements ComplianceRule {

    @Override
    public List<ComplianceFinding> evaluate(Trip trip) {
        List<ComplianceFinding> findings = new ArrayList<>();
        AirlinePolicy policy = trip.getAirlinePolicy();

        int personalCount = 0;
        int carryOnCount = 0;
        int checkedCount = 0;

        for (Luggage bag : trip.getLuggageContainers()) {
            // Only count bags that actually have items packed (or all active bags if checking allowance)
            boolean hasItems = !bag.getItems().isEmpty();
            switch (bag.getCategory()) {
                case "PERSONAL_ITEM" -> {
                    if (hasItems) personalCount++;
                    checkBagLimits(bag, policy.getMaxPersonalItemDimensions(), policy.getMaxPersonalItemWeightKg(), policy, findings);
                }
                case "CARRY_ON" -> {
                    if (hasItems) carryOnCount++;
                    checkBagLimits(bag, policy.getMaxCarryOnDimensions(), policy.getMaxCarryOnWeightKg(), policy, findings);
                }
                case "CHECKED_BAG" -> {
                    if (hasItems) checkedCount++;
                    checkBagLimits(bag, policy.getMaxCheckedDimensions(), policy.getMaxCheckedWeightKg(), policy, findings);
                }
                default -> { }
            }
        }

        if (personalCount > policy.getMaxPersonalItems()) {
            findings.add(new ComplianceFinding(
                    ComplianceSeverity.WARNING,
                    "Airline Allowance",
                    null,
                    null,
                    policy.getTierName() + " allows at most " + policy.getMaxPersonalItems()
                            + " personal item(s), but you packed " + personalCount + "."
            ));
        }
        if (carryOnCount > policy.getMaxCarryOns()) {
            findings.add(new ComplianceFinding(
                    ComplianceSeverity.WARNING,
                    "Airline Allowance",
                    null,
                    null,
                    policy.getTierName() + " includes " + policy.getMaxCarryOns()
                            + " carry-on bag(s); packing a Carry-On may require an add-on fee."
            ));
        }
        if (checkedCount > policy.getMaxCheckedBags()) {
            findings.add(new ComplianceFinding(
                    ComplianceSeverity.WARNING,
                    "Airline Allowance",
                    null,
                    null,
                    policy.getTierName() + " includes " + policy.getMaxCheckedBags()
                            + " checked bag(s); packing " + checkedCount + " checked bag(s) may incur extra baggage fees."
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
