package com.packwise.policy;

import com.packwise.model.Trip;

import java.util.List;

/**
 * Polymorphic validation rule evaluated against a Trip's luggage and items.
 */
public interface ComplianceRule {
    List<ComplianceFinding> evaluate(Trip trip);
}
