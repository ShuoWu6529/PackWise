package com.packwise.web.dto;

import com.packwise.service.LuggageAdviceProvider;
import com.packwise.service.TipProvider;

import java.util.List;

/**
 * Read-only snapshot of the luggage recommendation and travel tips.
 */
public record AdvisoryView(String recommendedBagType, List<String> recommendedFeatures, List<String> tips) {

    public static AdvisoryView from(LuggageAdviceProvider luggageAdvice, TipProvider tipProvider) {
        return new AdvisoryView(
                luggageAdvice.getRecommendedBagType(),
                luggageAdvice.getRecommendedFeatures(),
                tipProvider.getTips()
        );
    }
}
