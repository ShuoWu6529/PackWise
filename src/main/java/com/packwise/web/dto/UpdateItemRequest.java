package com.packwise.web.dto;

/**
 * JSON body of PUT /api/items/{id}. liquidMl is optional (null keeps the current value).
 */
public record UpdateItemRequest(double weightKg, double volumeL, Integer liquidMl) {
}
