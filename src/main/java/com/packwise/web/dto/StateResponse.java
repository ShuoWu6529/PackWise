package com.packwise.web.dto;

import com.packwise.policy.ComplianceFinding;

import java.util.List;

/**
 * JSON body returned by GET /api/state and by every request that changes the trip.
 */
public record StateResponse(TripView trip, List<ComplianceFinding> findings, AdvisoryView advisory) {
}
