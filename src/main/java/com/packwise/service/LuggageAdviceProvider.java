package com.packwise.service;

import java.util.List;

/**
 * Anything that can recommend a type of luggage and the features it should have.
 */
public interface LuggageAdviceProvider {
    String getRecommendedBagType();

    List<String> getRecommendedFeatures();
}
