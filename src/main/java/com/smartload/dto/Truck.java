package com.smartload.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Represents a truck with capacity constraints.
 * 
 * <p>This DTO contains the truck's identifier and maximum weight/volume
 * capacity that must be respected when selecting orders.
 */
public class Truck {
    @NotBlank(message = "Truck ID is required")
    private String id;

    @NotNull(message = "Max weight is required")
    @Min(value = 1, message = "Max weight must be positive")
    private Long maxWeightLbs;

    @NotNull(message = "Max volume is required")
    @Min(value = 1, message = "Max volume must be positive")
    private Long maxVolumeCuft;

    public Truck() {
    }

    public Truck(String id, Long maxWeightLbs, Long maxVolumeCuft) {
        this.id = id;
        this.maxWeightLbs = maxWeightLbs;
        this.maxVolumeCuft = maxVolumeCuft;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Long getMaxWeightLbs() {
        return maxWeightLbs;
    }

    public void setMaxWeightLbs(Long maxWeightLbs) {
        this.maxWeightLbs = maxWeightLbs;
    }

    public Long getMaxVolumeCuft() {
        return maxVolumeCuft;
    }

    public void setMaxVolumeCuft(Long maxVolumeCuft) {
        this.maxVolumeCuft = maxVolumeCuft;
    }
}
