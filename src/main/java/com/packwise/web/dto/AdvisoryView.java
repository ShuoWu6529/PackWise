package com.packwise.web.dto;

import com.packwise.service.TipsEngine;

import java.util.List;

/**
 * Read-only snapshot of the luggage recommendation and travel tips.
 */
public record AdvisoryView(String recommendedBagType, List<String> recommendedFeatures, List<String> tips) {

    public static AdvisoryView from(TipsEngine tipsEngine) {
        return new AdvisoryView(
                tipsEngine.getRecommendedBagType(),
                tipsEngine.getRecommendedFeatures(),
                tipsEngine.getDynamicTips()
        );
    }
}
