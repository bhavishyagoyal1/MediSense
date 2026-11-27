package com.medisense.dto;

import com.medisense.model.TriageLevel;

public class TriageDto {
    private TriageLevel level;
    private String levelLabel;
    private String title;
    private String explanation;
    private boolean isEmergency;

    public TriageDto() {
    }

    public TriageDto(TriageLevel level, String title, String explanation, boolean isEmergency) {
        this.level = level;
        this.levelLabel = level != null ? level.getDisplayLabel() : null;
        this.title = title;
        this.explanation = explanation;
        this.isEmergency = isEmergency;
    }

    public TriageLevel getLevel() {
        return level;
    }

    public void setLevel(TriageLevel level) {
        this.level = level;
        this.levelLabel = level != null ? level.getDisplayLabel() : null;
    }

    public String getLevelLabel() {
        return levelLabel;
    }

    public void setLevelLabel(String levelLabel) {
        this.levelLabel = levelLabel;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public boolean isEmergency() {
        return isEmergency;
    }

    public void setEmergency(boolean emergency) {
        isEmergency = emergency;
    }
}
