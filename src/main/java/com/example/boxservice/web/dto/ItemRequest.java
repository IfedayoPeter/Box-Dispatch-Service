package com.example.boxservice.web.dto;

import com.example.boxservice.domain.BoxLimits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ItemRequest(

        @NotBlank(message = "name is required")
        @Pattern(regexp = BoxLimits.ITEM_NAME_PATTERN,
                message = "name may contain only letters, numbers, hyphen and underscore")
        String name,

        @NotNull(message = "weight is required")
        @Min(value = 1, message = "weight must be at least 1 gram")
        Integer weight,

        @NotBlank(message = "code is required")
        @Pattern(regexp = BoxLimits.ITEM_CODE_PATTERN,
                message = "code may contain only upper case letters, numbers and underscore")
        String code) {
}
