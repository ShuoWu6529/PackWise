package com.packwise.service;

import com.packwise.model.Trip;
import com.packwise.policy.ComplianceFinding;
import com.packwise.policy.ComplianceRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Observer that evaluates all registered ComplianceRules whenever the Trip changes.
 */
public class ComplianceObserver implements TripObserver {
    private final List<ComplianceRule> rules;
    private List<ComplianceFinding> latestFindings = new ArrayList<>();

    public ComplianceObserver(List<ComplianceRule> rules) {
        this.rules = new ArrayList<>(rules);
    }

    @Override
    public void onTripUpdated(Trip trip) {
        List<ComplianceFinding> combined = new ArrayList<>();
        for (ComplianceRule rule : rules) {
            combined.addAll(rule.evaluate(trip));
        }
        this.latestFindings = combined;
    }

    public List<ComplianceFinding> getLatestFindings() {
        return Collections.unmodifiableList(latestFindings);
    }
}
