package com.packwise.policy;

import com.packwise.model.ItemTag;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
import com.packwise.model.Trip;

import java.util.ArrayList;
import java.util.List;

/**
 * Enforces aviation security regulations:
 * - Liquids over 100 ml are not permitted in cabin bags (Personal Item / Carry-On).
 * - Lithium batteries (power banks, laptops, spare batteries) must travel in cabin bags, never in checked luggage.
 * - Power banks / lithium batteries over 27,000 mAh (~100 Wh) are prohibited on commercial flights.
 */
public class SecurityRule implements ComplianceRule {
    public static final int MAX_CABIN_LIQUID_ML = 100;
    /** About 100 Wh at 3.7 V: the FAA/IATA limit for batteries on a passenger flight. */
    public static final int MAX_BATTERY_MAH = 27_000;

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
                                    + " ml) exceeds the 100 ml cabin liquid limit in " + bag.getName()
                                    + ". Move to Checked Bag or downsize to <=100 ml."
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

                checkBatteryCapacity(item, bag.getId(), findings);
            }
        }

        // Check unpacked items for >27,000 mAh flight prohibition (general battery reminders are travel tips)
        for (PackableItem item : trip.getUnpackedItems()) {
            checkBatteryCapacity(item, null, findings);
        }

        return findings;
    }

    private void checkBatteryCapacity(PackableItem item, String bagId, List<ComplianceFinding> findings) {
        if (item.getBatteryMah() > MAX_BATTERY_MAH) {
            findings.add(new ComplianceFinding(
                    ComplianceSeverity.PROHIBITED,
                    "Security (Battery Capacity)",
                    bagId,
                    item.getId(),
                    "PROHIBITED: \"" + item.getName() + "\" (" + item.getBatteryMah()
                            + " mAh) exceeds the 27,000 mAh (100 Wh) FAA/IATA flight limit and cannot be brought onboard."
            ));
        }
    }
}
