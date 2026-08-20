package com.example.boxservice.domain;

public enum BoxState {
    IDLE,
    LOADING,
    LOADED,
    DELIVERING,
    DELIVERED,
    RETURNING;

    public boolean acceptsItems() {
        return this == IDLE || this == LOADING;
    }
}
