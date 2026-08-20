package com.example.boxservice.service;

import com.example.boxservice.domain.Box;
import com.example.boxservice.domain.BoxLimits;
import com.example.boxservice.domain.BoxState;
import com.example.boxservice.domain.Item;
import com.example.boxservice.repository.BoxRepository;
import com.example.boxservice.web.dto.CreateBoxRequest;
import com.example.boxservice.web.dto.ItemRequest;
import com.example.boxservice.web.dto.LoadItemsRequest;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BoxService {
    private final BoxRepository boxRepository;

    public BoxService(BoxRepository boxRepository) {
        this.boxRepository = boxRepository;
    }

    public Box createBox(CreateBoxRequest request) {
        if (boxRepository.existsByTxref(request.txref())) {
            throw new DuplicateBoxException(request.txref());
        }
        Box box = new Box(
                request.txref(),
                request.weightLimit(),
                request.batteryCapacity(),
                request.stateOrDefault());
        return boxRepository.save(box);
    }

    public Box loadItems(String txref, LoadItemsRequest request) {
        Box box = boxRepository.findByTxrefForUpdate(txref)
                .orElseThrow(() -> new BoxNotFoundException(txref));

        if (!box.getState().acceptsItems()) {
            throw new BoxLoadException(
                    "Box '" + txref + "' is in state " + box.getState()
                            + " and cannot accept items");
        }

        if (box.getBatteryCapacity() < BoxLimits.MIN_BATTERY_FOR_LOADING) {
            throw new BoxLoadException(
                    "Box '" + txref + "' has battery " + box.getBatteryCapacity()
                            + "%, which is below the " + BoxLimits.MIN_BATTERY_FOR_LOADING
                            + "% required for loading");
        }

        int incoming = request.items().stream()
                .mapToInt(ItemRequest::weight)
                .sum();

        if (incoming > box.remainingCapacity()) {
            throw new BoxLoadException(
                    "Loading " + incoming + "g would exceed the capacity of box '"
                            + txref + "': limit " + box.getWeightLimit()
                            + "g, already loaded " + box.loadedWeight()
                            + "g, remaining " + box.remainingCapacity() + "g");
        }

        box.setState(BoxState.LOADING);
        for (ItemRequest item : request.items()) {
            box.addItem(new Item(item.name(), item.weight(), item.code()));
        }
        if (box.remainingCapacity() == 0) {
            box.setState(BoxState.LOADED);
        }

        return boxRepository.save(box);
    }

    @Transactional(readOnly = true)
    public List<Item> getLoadedItems(String txref) {
        return requireBox(txref).getItems();
    }

    @Transactional(readOnly = true)
    public List<Box> getAvailableBoxes() {
        return boxRepository.findAvailableForLoading(
                List.of(BoxState.IDLE, BoxState.LOADING),
                BoxLimits.MIN_BATTERY_FOR_LOADING);
    }

    @Transactional(readOnly = true)
    public Box getBox(String txref) {
        return requireBox(txref);
    }

    private Box requireBox(String txref) {
        return boxRepository.findByTxref(txref)
                .orElseThrow(() -> new BoxNotFoundException(txref));
    }
}
