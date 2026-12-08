package com.packwise.service;

import com.packwise.policy.ComplianceFinding;

import java.util.List;

/**
 * Anything that can report the compliance findings it produced on the latest trip update.
 * Kept separate from TripObserver so each interface stays small (Interface Segregation).
 */
public interface FindingProvider {
    List<ComplianceFinding> getLatestFindings();
}
