package com.packwise.policy;

import com.packwise.model.Destination;
import com.packwise.model.ItemTag;
import com.packwise.model.Luggage;
import com.packwise.model.PackableItem;
import com.packwise.model.Trip;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks packed and unpacked items against the destination country's customs prohibitions
 * (e.g., meat and fresh produce bans when entering Japan or Australia).
 */
public class CustomsProhibitionRule implements ComplianceRule {

    @Override
    public List<ComplianceFinding> evaluate(Trip trip) {
        List<ComplianceFinding> findings = new ArrayList<>();
        Destination destination = trip.getDestination();

        for (Luggage bag : trip.getLuggageContainers()) {
            for (PackableItem item : bag.getItems()) {
                checkItem(item, bag.getId(), bag.getName(), destination, findings);
            }
        }

        for (PackableItem item : trip.getUnpackedItems()) {
            checkItem(item, null, "Unpacked List", destination, findings);
        }

        return findings;
    }

    private void checkItem(PackableItem item, String bagId, String locationName,
                           Destination destination, List<ComplianceFinding> findings) {
        for (ItemTag tag : item.getTags()) {
            if (destination.prohibits(tag)) {
                findings.add(new ComplianceFinding(
                        ComplianceSeverity.PROHIBITED,
                        "Customs Ban (" + destination.getName() + ")",
                        bagId,
                        item.getId(),
                        "PROHIBITED: \"" + item.getName() + "\" in " + locationName
                                + " is banned by " + destination.getName() + " customs. "
                                + destination.getCustomsSummary()
                ));
            }
        }
    }
}
