package com.packwise.service;

import java.util.List;

/**
 * Anything that can give the traveler short, readable travel tips.
 */
public interface TipProvider {
    List<String> getTips();
}
