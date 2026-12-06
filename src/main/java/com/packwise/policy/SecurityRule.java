package com.packwise.policy;

import com.packwise.model.ItemTag;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
import com.packwise.model.Trip;

import java.util.ArrayList;
import java.util.List;

/**
 * Enforces aviation security regulations:
 * - Liquids over 100ml are not permitted in cabin bags (Personal Item / Carry-On).
 * - Lithium batteries (power banks, laptops, spare batteries) must travel in cabin bags, never in checked luggage.
 */
public class SecurityRule implements ComplianceRule {
    public static final int MAX_CABIN_LIQUID_ML = 100;

    @Override
    public List<ComplianceFinding> evaluate(Trip trip) {
        List<ComplianceFinding> findings = new ArrayList<>();

        for (Luggage bag : trip.getLuggageContainers()) {
            for (PackableItem item : bag.getItems()) {
                if (bag.isCabinBag() && item.hasTag(ItemTag.LIQUID) && item.getLiquidMl() > MAX_CABIN_LIQUID_ML) {
                    findings.add(new ComplianceFinding(
                            ComplianceSeverity.ERROR,
                            "Security (Liquids)",
                            bag.getId(),
                            item.getId(),
                            "\"" + item.getName() + "\" (" + item.getLiquidMl()
                                    + "ml) exceeds the 100ml cabin liquid limit in " + bag.getName()
                                    + ". Move to Checked Bag or downsize to <=100ml."
                    ));
                }

                if (!bag.isCabinBag() && item.hasTag(ItemTag.LITHIUM_BATTERY)) {
                    findings.add(new ComplianceFinding(
                            ComplianceSeverity.ERROR,
                            "Security (Lithium Battery)",
                            bag.getId(),
                            item.getId(),
                            "\"" + item.getName() + "\" contains a lithium battery and CANNOT be packed in "
                                    + bag.getName() + ". Move it to your Carry-On or Personal Item."
                    ));
                }
            }
        }

        // Helpful reminder for unpacked lithium batteries
        for (PackableItem item : trip.getUnpackedItems()) {
            if (item.hasTag(ItemTag.LITHIUM_BATTERY)) {
                findings.add(new ComplianceFinding(
                        ComplianceSeverity.TIP,
                        "Battery Reminder",
                        null,
                        item.getId(),
                        "Remember to pack \"" + item.getName() + "\" in a cabin bag (Personal Item or Carry-On)."
                ));
            }
        }

        return findings;
    }
}
