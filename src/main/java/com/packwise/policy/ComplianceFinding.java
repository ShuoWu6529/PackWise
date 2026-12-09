package com.packwise.policy;

/**
 * Represents a single compliance issue, warning, or advisory tip produced by a ComplianceRule or the CapacityObserver.
 */
public class ComplianceFinding {
    private final ComplianceSeverity severity;
    private final String category;
    private final String bagId;
    private final String itemId;
    private final String message;

    public ComplianceFinding(ComplianceSeverity severity, String category, String bagId, String itemId, String message) {
        this.severity = severity;
        this.category = category;
        this.bagId = bagId;
        this.itemId = itemId;
        this.message = message;
    }

    public ComplianceSeverity getSeverity() {
        return severity;
    }

    public String getCategory() {
        return category;
    }

    public String getBagId() {
        return bagId;
    }

    public String getItemId() {
        return itemId;
    }

    public String getMessage() {
        return message;
    }
}
