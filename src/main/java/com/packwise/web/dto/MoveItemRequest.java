package com.packwise.web.dto;

/**
 * JSON body of POST /api/items/{id}/move. Target is a bag id or "UNPACKED".
 */
public record MoveItemRequest(String targetContainerId) {
}
