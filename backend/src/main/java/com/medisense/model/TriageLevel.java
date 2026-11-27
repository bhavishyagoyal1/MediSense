package com.medisense.model;

public enum TriageLevel {
    LOW("LOW", "General supportive self-care"),
    MODERATE("MODERATE", "Consider professional medical advice"),
    HIGH_URGENT("HIGH / URGENT", "Seek prompt professional medical care"),
    EMERGENCY("EMERGENCY", "Immediate emergency medical attention required");

    private final String displayLabel;
    private final String defaultTitle;

    TriageLevel(String displayLabel, String defaultTitle) {
        this.displayLabel = displayLabel;
        this.defaultTitle = defaultTitle;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public String getDefaultTitle() {
        return defaultTitle;
    }
}
