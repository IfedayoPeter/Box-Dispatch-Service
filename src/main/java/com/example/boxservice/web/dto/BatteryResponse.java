package com.example.boxservice.web.dto;

import com.example.boxservice.domain.Box;

public record BatteryResponse(String txref, int batteryCapacity) {
    public static BatteryResponse from(Box box) {
        return new BatteryResponse(box.getTxref(), box.getBatteryCapacity());
    }
}
