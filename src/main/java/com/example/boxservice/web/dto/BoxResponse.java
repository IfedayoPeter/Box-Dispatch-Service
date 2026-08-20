package com.example.boxservice.web.dto;

import com.example.boxservice.domain.Box;
import com.example.boxservice.domain.BoxState;

public record BoxResponse(
        String txref,
        int weightLimit,
        int loadedWeight,
        int remainingCapacity,
        int batteryCapacity,
        BoxState state) {
    public static BoxResponse from(Box box) {
        return new BoxResponse(
                box.getTxref(),
                box.getWeightLimit(),
                box.loadedWeight(),
                box.remainingCapacity(),
                box.getBatteryCapacity(),
                box.getState());
    }
}
