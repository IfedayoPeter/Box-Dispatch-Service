package com.example.boxservice.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "box")
public class Box {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = BoxLimits.TXREF_MAX_LENGTH)
    private String txref;

    @Column(name = "weight_limit", nullable = false)
    private int weightLimit;

    @Column(name = "battery_capacity", nullable = false)
    private int batteryCapacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private BoxState state;

    @Version
    private Long version;

    @OneToMany(mappedBy = "box", cascade = CascadeType.ALL,
            orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Item> items = new ArrayList<>();

    protected Box() {
    }

    public Box(String txref, int weightLimit, int batteryCapacity, BoxState state) {
        this.txref = txref;
        this.weightLimit = weightLimit;
        this.batteryCapacity = batteryCapacity;
        this.state = state;
    }

    public int loadedWeight() {
        return items.stream().mapToInt(Item::getWeight).sum();
    }

    public int remainingCapacity() {
        return weightLimit - loadedWeight();
    }

    public void addItem(Item item) {
        items.add(item);
        item.setBox(this);
    }

    public Long getId() {
        return id;
    }

    public String getTxref() {
        return txref;
    }

    public int getWeightLimit() {
        return weightLimit;
    }

    public int getBatteryCapacity() {
        return batteryCapacity;
    }

    public void setBatteryCapacity(int batteryCapacity) {
        this.batteryCapacity = batteryCapacity;
    }

    public BoxState getState() {
        return state;
    }

    public void setState(BoxState state) {
        this.state = state;
    }

    public List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }
}
