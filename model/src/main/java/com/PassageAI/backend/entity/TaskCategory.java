package com.PassageAI.backend.entity;

public enum TaskCategory {
    APPLICATION,
    DOCUMENT,
    FINANCIAL,
    VISA,
    DEPARTURE,
    ARRIVAL,
    OTHER;

    /**
     * Departure and arrival tasks belong to the travel plans (F19, F20). They
     * are not part of the application timeline or its progress.
     */
    public boolean isTravel() {
        return this == DEPARTURE || this == ARRIVAL;
    }
}
