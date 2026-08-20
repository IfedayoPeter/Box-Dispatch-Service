package com.example.boxservice.web;

import com.example.boxservice.domain.Box;
import com.example.boxservice.service.BoxService;
import com.example.boxservice.web.dto.BatteryResponse;
import com.example.boxservice.web.dto.BoxResponse;
import com.example.boxservice.web.dto.CreateBoxRequest;
import com.example.boxservice.web.dto.ErrorResponse;
import com.example.boxservice.web.dto.ItemResponse;
import com.example.boxservice.web.dto.LoadItemsRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/boxes")
@Tag(name = "Boxes", description = "Register, load and inspect delivery boxes")
public class BoxController {
    private final BoxService boxService;

    public BoxController(BoxService boxService) {
        this.boxService = boxService;
    }

    @Operation(summary = "Create a box",
            description = "Registers a new box. State is optional and defaults to IDLE.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Box created"),
            @ApiResponse(responseCode = "400", description = "Validation failed",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "A box with that txref already exists",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping
    public ResponseEntity<BoxResponse> createBox(@Valid @RequestBody CreateBoxRequest request) {
        Box box = boxService.createBox(request);
        return ResponseEntity
                .created(URI.create("/api/boxes/" + box.getTxref()))
                .body(BoxResponse.from(box));
    }

    @Operation(summary = "Load a box with items",
            description = """
                    Adds items to a box. The batch is all-or-nothing: if any item would \
                    breach the weight limit, nothing is stored.

                    Rejected with 409 when the box is below 25% battery, when the load \
                    would exceed the weight limit, or when the box is not in a state \
                    that accepts items.""")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Items loaded"),
            @ApiResponse(responseCode = "400", description = "Validation failed",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "No such box",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Rejected by a business rule",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @PostMapping("/{txref}/items")
    public BoxResponse loadItems(
            @Parameter(description = "Box reference", example = "BOX-0001")
            @PathVariable String txref,
            @Valid @RequestBody LoadItemsRequest request) {
        return BoxResponse.from(boxService.loadItems(txref, request));
    }

    @Operation(summary = "Check loaded items for a given box")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Items listed"),
            @ApiResponse(responseCode = "404", description = "No such box",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{txref}/items")
    public List<ItemResponse> getLoadedItems(
            @Parameter(description = "Box reference", example = "BOX-0003")
            @PathVariable String txref) {
        return boxService.getLoadedItems(txref).stream()
                .map(ItemResponse::from)
                .toList();
    }

    @Operation(summary = "Check available boxes for loading",
            description = """
                    Returns boxes in a loadable state (IDLE or LOADING) that are at or \
                    above 25% battery and still have spare capacity.""")
    @ApiResponse(responseCode = "200", description = "Available boxes listed")
    @GetMapping("/available")
    public List<BoxResponse> getAvailableBoxes() {
        return boxService.getAvailableBoxes().stream()
                .map(BoxResponse::from)
                .toList();
    }

    @Operation(summary = "Check battery level for a given box")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Battery level reported"),
            @ApiResponse(responseCode = "404", description = "No such box",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{txref}/battery")
    public BatteryResponse getBattery(
            @Parameter(description = "Box reference", example = "BOX-0002")
            @PathVariable String txref) {
        return BatteryResponse.from(boxService.getBox(txref));
    }

    @Operation(summary = "Get a single box",
            description = "Supports the Location header returned when a box is created.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Box found"),
            @ApiResponse(responseCode = "404", description = "No such box",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    })
    @GetMapping("/{txref}")
    public BoxResponse getBox(
            @Parameter(description = "Box reference", example = "BOX-0001")
            @PathVariable String txref) {
        return BoxResponse.from(boxService.getBox(txref));
    }
}
