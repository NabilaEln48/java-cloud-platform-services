package com.eln.cloudplatform.model;

/** Instance size: capacity units consumed in a region and price multiplier. */
public enum SizeTier {
    SMALL(1, 1),
    MEDIUM(2, 2),
    LARGE(4, 4),
    XLARGE(8, 8);

    private final int capacityUnits;
    private final int priceMultiplier;

    SizeTier(int capacityUnits, int priceMultiplier) {
        this.capacityUnits = capacityUnits;
        this.priceMultiplier = priceMultiplier;
    }

    public int getCapacityUnits() { return capacityUnits; }
    public int getPriceMultiplier() { return priceMultiplier; }
}
