package com.example.boxservice.web.dto;

import com.example.boxservice.domain.BoxLimits;
import com.example.boxservice.domain.BoxState;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBoxRequest(

        @NotBlank(message = "txref is required")
        @Size(max = BoxLimits.TXREF_MAX_LENGTH,
                message = "txref must be at most " + BoxLimits.TXREF_MAX_LENGTH + " characters")
        String txref,

        @NotNull(message = "weightLimit is required")
        @Min(value = 1, message = "weightLimit must be at least 1 gram")
        @Max(value = BoxLimits.MAX_WEIGHT_LIMIT_GRAMS,
                message = "weightLimit must not exceed " + BoxLimits.MAX_WEIGHT_LIMIT_GRAMS + " grams")
        Integer weightLimit,

        @NotNull(message = "batteryCapacity is required")
        @Min(value = 0, message = "batteryCapacity must be between 0 and 100")
        @Max(value = 100, message = "batteryCapacity must be between 0 and 100")
        Integer batteryCapacity,

        BoxState state) {
    public BoxState stateOrDefault() {
        return state == null ? BoxState.IDLE : state;
    }
}
