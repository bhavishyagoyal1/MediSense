package com.medisense.dto;

import java.time.Instant;

public class HealthResponseDto {
    private String status;
    private String database;
    private String placesProvider;
    private String modelService;
    private String knowledgeBase;
    private Instant timestamp;

    public HealthResponseDto() {
        this.timestamp = Instant.now();
    }

    public HealthResponseDto(String status, String database, String placesProvider, String modelService, String knowledgeBase) {
        this.status = status;
        this.database = database;
        this.placesProvider = placesProvider;
        this.modelService = modelService;
        this.knowledgeBase = knowledgeBase;
        this.timestamp = Instant.now();
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public String getPlacesProvider() {
        return placesProvider;
    }

    public void setPlacesProvider(String placesProvider) {
        this.placesProvider = placesProvider;
    }

    public String getModelService() {
        return modelService;
    }

    public void setModelService(String modelService) {
        this.modelService = modelService;
    }

    public String getKnowledgeBase() {
        return knowledgeBase;
    }

    public void setKnowledgeBase(String knowledgeBase) {
        this.knowledgeBase = knowledgeBase;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
