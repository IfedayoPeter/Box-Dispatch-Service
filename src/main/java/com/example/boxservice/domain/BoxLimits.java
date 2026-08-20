package com.example.boxservice.domain;

public final class BoxLimits {
    private BoxLimits() {
    }

    public static final int TXREF_MAX_LENGTH = 20;

    public static final int MAX_WEIGHT_LIMIT_GRAMS = 500;

    public static final int MIN_BATTERY_FOR_LOADING = 25;

    public static final String ITEM_NAME_PATTERN = "^[A-Za-z0-9_-]+$";

    public static final String ITEM_CODE_PATTERN = "^[A-Z0-9_]+$";
}
