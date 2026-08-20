package com.example.boxservice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.boxservice.domain.Box;
import com.example.boxservice.domain.BoxState;
import com.example.boxservice.repository.BoxRepository;
import com.example.boxservice.web.dto.CreateBoxRequest;
import com.example.boxservice.web.dto.ItemRequest;
import com.example.boxservice.web.dto.LoadItemsRequest;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

@TestPropertySource(properties = "app.open-browser=false")
@SpringBootTest
@Transactional
class BoxServiceTest {
    @Autowired
    private BoxService boxService;

    @Autowired
    private BoxRepository boxRepository;

    private String uniqueRef;

    @BeforeEach
    void setUp() {
        uniqueRef = "T-" + System.nanoTime() % 100000000L;
    }

    private Box givenBox(int weightLimit, int battery, BoxState state) {
        return boxRepository.save(new Box(uniqueRef, weightLimit, battery, state));
    }

    private LoadItemsRequest load(int... weights) {
        List<ItemRequest> items = new java.util.ArrayList<>();
        for (int i = 0; i < weights.length; i++) {
            items.add(new ItemRequest("Item_" + i, weights[i], "CODE_" + i));
        }
        return new LoadItemsRequest(items);
    }

    @Test
    @DisplayName("a new box defaults to IDLE")
    void createsBoxWithDefaultState() {
        Box box = boxService.createBox(
                new CreateBoxRequest(uniqueRef, 500, 80, null));

        assertThat(box.getState()).isEqualTo(BoxState.IDLE);
        assertThat(box.getTxref()).isEqualTo(uniqueRef);
        assertThat(box.remainingCapacity()).isEqualTo(500);
    }

    @Test
    @DisplayName("a duplicate txref is rejected")
    void rejectsDuplicateTxref() {
        boxService.createBox(new CreateBoxRequest(uniqueRef, 500, 80, null));

        assertThatThrownBy(() -> boxService.createBox(
                new CreateBoxRequest(uniqueRef, 400, 70, null)))
                .isInstanceOf(DuplicateBoxException.class);
    }

    @Test
    @DisplayName("loading beyond the weight limit is rejected")
    void rejectsOverweightLoad() {
        givenBox(100, 100, BoxState.IDLE);

        assertThatThrownBy(() -> boxService.loadItems(uniqueRef, load(60, 50)))
                .isInstanceOf(BoxLoadException.class)
                .hasMessageContaining("exceed the capacity");
    }

    @Test
    @DisplayName("a load exactly at the weight limit is accepted and marks the box LOADED")
    void acceptsLoadAtExactLimit() {
        givenBox(100, 100, BoxState.IDLE);

        Box box = boxService.loadItems(uniqueRef, load(60, 40));

        assertThat(box.loadedWeight()).isEqualTo(100);
        assertThat(box.remainingCapacity()).isZero();
        assertThat(box.getState()).isEqualTo(BoxState.LOADED);
    }

    @Test
    @DisplayName("loading below 25% battery is rejected")
    void rejectsLoadBelowBatteryThreshold() {
        givenBox(500, 24, BoxState.IDLE);

        assertThatThrownBy(() -> boxService.loadItems(uniqueRef, load(10)))
                .isInstanceOf(BoxLoadException.class)
                .hasMessageContaining("below the 25% required");
    }

    @Test
    @DisplayName("loading at exactly 25% battery is allowed")
    void allowsLoadAtBatteryBoundary() {
        givenBox(500, 25, BoxState.IDLE);

        Box box = boxService.loadItems(uniqueRef, load(10));

        assertThat(box.loadedWeight()).isEqualTo(10);
        assertThat(box.getState()).isEqualTo(BoxState.LOADING);
    }

    @Test
    @DisplayName("a box in flight cannot accept items")
    void rejectsLoadWhenStateDisallows() {
        givenBox(500, 100, BoxState.DELIVERING);

        assertThatThrownBy(() -> boxService.loadItems(uniqueRef, load(10)))
                .isInstanceOf(BoxLoadException.class)
                .hasMessageContaining("cannot accept items");
    }

    @Test
    @DisplayName("a rejected batch loads nothing at all")
    void rejectedBatchIsAtomic() {
        givenBox(100, 100, BoxState.IDLE);
        boxService.loadItems(uniqueRef, load(50));

        assertThatThrownBy(() -> boxService.loadItems(uniqueRef, load(30, 40)))
                .isInstanceOf(BoxLoadException.class);

        assertThat(boxService.getLoadedItems(uniqueRef)).hasSize(1);
        assertThat(boxService.getBox(uniqueRef).loadedWeight()).isEqualTo(50);
    }

    @Test
    @DisplayName("successive loads accumulate weight")
    void accumulatesAcrossLoads() {
        givenBox(200, 100, BoxState.IDLE);

        boxService.loadItems(uniqueRef, load(50));
        Box box = boxService.loadItems(uniqueRef, load(60));

        assertThat(box.loadedWeight()).isEqualTo(110);
        assertThat(box.remainingCapacity()).isEqualTo(90);
    }

    @Test
    @DisplayName("an unknown txref is reported as not found")
    void reportsUnknownBox() {
        assertThatThrownBy(() -> boxService.getLoadedItems("NO-SUCH-BOX"))
                .isInstanceOf(BoxNotFoundException.class);
    }

    @Test
    @DisplayName("available boxes exclude low battery, full and in-flight boxes")
    void listsOnlyAvailableBoxes() {
        List<String> available = boxService.getAvailableBoxes().stream()
                .map(Box::getTxref)
                .toList();

        assertThat(available).contains("BOX-0001", "BOX-0002", "BOX-0003", "BOX-0006");
        assertThat(available).doesNotContain(
                "BOX-0004",
                "BOX-0005",
                "BOX-0007",
                "BOX-0010");
    }
}
