package com.packwise.service;

import com.packwise.model.Trip;
import com.packwise.policy.ComplianceFinding;
import com.packwise.policy.ComplianceRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Observer that evaluates every ComplianceRule it was given whenever the Trip changes.
 * Rules are passed in, so new rules can be added without editing this class (Open/Closed).
 */
public class ComplianceObserver implements TripObserver, FindingProvider {
    private final List<ComplianceRule> rules;
    private List<ComplianceFinding> latestFindings = new ArrayList<>();

    public ComplianceObserver(List<ComplianceRule> rules) {
        if (rules == null || rules.isEmpty()) {
            throw new IllegalArgumentException("At least one compliance rule is required.");
        }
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

    @Override
    public List<ComplianceFinding> getLatestFindings() {
        return Collections.unmodifiableList(latestFindings);
    }
}
