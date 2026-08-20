package com.example.boxservice.web;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@TestPropertySource(properties = "app.open-browser=false")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BoxControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("POST /api/boxes registers a box")
    void createsBox() throws Exception {
        String body = """
                {"txref":"API-0001","weightLimit":500,"batteryCapacity":90}
                """;

        mockMvc.perform(post("/api/boxes")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.txref").value("API-0001"))
                .andExpect(jsonPath("$.state").value("IDLE"))
                .andExpect(jsonPath("$.remainingCapacity").value(500));
    }

    @Test
    @DisplayName("a weight limit above 500g is rejected with a JSON error")
    void rejectsExcessiveWeightLimit() throws Exception {
        String body = """
                {"txref":"API-0002","weightLimit":501,"batteryCapacity":90}
                """;

        mockMvc.perform(post("/api/boxes")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("weightLimit"));
    }

    @Test
    @DisplayName("a txref longer than 20 characters is rejected")
    void rejectsLongTxref() throws Exception {
        String body = """
                {"txref":"THIS-TXREF-IS-DEFINITELY-TOO-LONG","weightLimit":500,"batteryCapacity":90}
                """;

        mockMvc.perform(post("/api/boxes")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("txref"));
    }

    @Test
    @DisplayName("an item name with illegal characters is rejected")
    void rejectsInvalidItemName() throws Exception {
        String body = """
                {"items":[{"name":"bad name!","weight":10,"code":"CODE_1"}]}
                """;

        mockMvc.perform(post("/api/boxes/BOX-0001/items")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].message")
                        .value("name may contain only letters, numbers, hyphen and underscore"));
    }

    @Test
    @DisplayName("a lower-case item code is rejected")
    void rejectsLowerCaseItemCode() throws Exception {
        String body = """
                {"items":[{"name":"Item_1","weight":10,"code":"lower_case"}]}
                """;

        mockMvc.perform(post("/api/boxes/BOX-0001/items")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("items[0].code"));
    }

    @Test
    @DisplayName("POST items loads a box and reports the new weight")
    void loadsItems() throws Exception {
        String body = """
                {"items":[{"name":"Medicine_X","weight":100,"code":"MED_X_01"}]}
                """;

        mockMvc.perform(post("/api/boxes/BOX-0001/items")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loadedWeight").value(100))
                .andExpect(jsonPath("$.remainingCapacity").value(400))
                .andExpect(jsonPath("$.state").value("LOADING"));
    }

    @Test
    @DisplayName("loading a box below 25% battery returns 409")
    void rejectsLoadOnLowBattery() throws Exception {
        String body = """
                {"items":[{"name":"Item_1","weight":10,"code":"CODE_1"}]}
                """;

        mockMvc.perform(post("/api/boxes/BOX-0005/items")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(containsString("below the 25%")));
    }

    @Test
    @DisplayName("overloading a box returns 409")
    void rejectsOverload() throws Exception {
        String body = """
                {"items":[{"name":"Heavy_1","weight":600,"code":"HVY_1"}]}
                """;

        mockMvc.perform(post("/api/boxes/BOX-0001/items")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(containsString("exceed the capacity")));
    }

    @Test
    @DisplayName("GET items lists the preloaded contents of a box")
    void listsLoadedItems() throws Exception {
        mockMvc.perform(get("/api/boxes/BOX-0003/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].code").value("MED_A_001"));
    }

    @Test
    @DisplayName("GET /available resolves to the list, not the txref route")
    void listsAvailableBoxes() throws Exception {
        mockMvc.perform(get("/api/boxes/available"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.txref == 'BOX-0001')]").exists())
                .andExpect(jsonPath("$[?(@.txref == 'BOX-0005')]").doesNotExist())
                .andExpect(jsonPath("$[?(@.txref == 'BOX-0004')]").doesNotExist());
    }

    @Test
    @DisplayName("GET battery reports the level for a box")
    void reportsBatteryLevel() throws Exception {
        mockMvc.perform(get("/api/boxes/BOX-0002/battery"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.txref").value("BOX-0002"))
                .andExpect(jsonPath("$.batteryCapacity").value(75));
    }

    @Test
    @DisplayName("an unknown box returns a 404 JSON error")
    void reportsUnknownBox() throws Exception {
        mockMvc.perform(get("/api/boxes/NOPE/battery"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(containsString("No box found")));
    }

    @Test
    @DisplayName("malformed JSON returns a 400 JSON error, not an HTML page")
    void reportsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/boxes")
                        .contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
    }
}
