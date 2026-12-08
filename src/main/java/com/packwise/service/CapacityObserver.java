package com.packwise.service;

import com.packwise.model.CapacityStatus;
import com.packwise.model.Luggage;
import com.packwise.model.Trip;
import com.packwise.policy.ComplianceFinding;
import com.packwise.policy.ComplianceSeverity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Observer that monitors each luggage container's volume usage and generates overflow / tight-fit alerts.
 */
public class CapacityObserver implements TripObserver, FindingProvider {
    private List<ComplianceFinding> latestFindings = new ArrayList<>();

    @Override
    public void onTripUpdated(Trip trip) {
        List<ComplianceFinding> findings = new ArrayList<>();
        for (Luggage bag : trip.getLuggageContainers()) {
            CapacityStatus status = bag.getCapacityStatus();
            if (status == CapacityStatus.OVERFLOW) {
                findings.add(new ComplianceFinding(
                        ComplianceSeverity.ERROR,
                        "Risk of Overflow!",
                        bag.getId(),
                        null,
                        String.format("Risk of Overflow! %s is at %.1f%% capacity (%.1f L / %.1f L). Move items to a larger bag.",
                                bag.getName(), bag.getFillPercentage(), bag.getUsedVolumeL(), bag.getMaxCapacityL())
                ));
            } else if (status == CapacityStatus.TIGHT) {
                findings.add(new ComplianceFinding(
                        ComplianceSeverity.WARNING,
                        "Tight Fit",
                        bag.getId(),
                        null,
                        String.format("%s is %.1f%% full (%.1f L / %.1f L) — little space left for souvenirs.",
                                bag.getName(), bag.getFillPercentage(), bag.getUsedVolumeL(), bag.getMaxCapacityL())
                ));
            }
        }
        this.latestFindings = findings;
    }

    @Override
    public List<ComplianceFinding> getLatestFindings() {
        return Collections.unmodifiableList(latestFindings);
    }
}
