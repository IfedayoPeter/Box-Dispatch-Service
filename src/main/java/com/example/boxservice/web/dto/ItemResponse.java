package com.example.boxservice.web.dto;

import com.example.boxservice.domain.Item;

public record ItemResponse(String name, int weight, String code) {
    public static ItemResponse from(Item item) {
        return new ItemResponse(item.getName(), item.getWeight(), item.getCode());
    }
}
