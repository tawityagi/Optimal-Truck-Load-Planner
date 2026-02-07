package com.smartload.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Represents a shipping order that can be assigned to a truck.
 * 
 * <p>Each order has:
 * <ul>
 *   <li>Revenue (payout_cents) - what the carrier earns for this order</li>
 *   <li>Resource requirements (weight, volume)</li>
 *   <li>Route information (origin, destination)</li>
 *   <li>Time constraints (pickup_date, delivery_date)</li>
 *   <li>Special handling requirements (is_hazmat)</li>
 * </ul>
 * 
 * <p>Note: All monetary values are stored in cents (integer) to avoid
 * floating-point precision issues.
 */
public class Order {
    @NotBlank(message = "Order ID is required")
    private String id;

    @NotNull(message = "Payout is required")
    @Min(value = 0, message = "Payout must be non-negative")
    @JsonProperty("payout_cents")
    private Long payoutCents;

    @NotNull(message = "Weight is required")
    @Min(value = 1, message = "Weight must be positive")
    @JsonProperty("weight_lbs")
    private Long weightLbs;

    @NotNull(message = "Volume is required")
    @Min(value = 1, message = "Volume must be positive")
    @JsonProperty("volume_cuft")
    private Long volumeCuft;

    @NotBlank(message = "Origin is required")
    private String origin;

    @NotBlank(message = "Destination is required")
    private String destination;

    @NotBlank(message = "Pickup date is required")
    @JsonProperty("pickup_date")
    private String pickupDate;

    @NotBlank(message = "Delivery date is required")
    @JsonProperty("delivery_date")
    private String deliveryDate;

    @NotNull(message = "Hazmat flag is required")
    @JsonProperty("is_hazmat")
    private Boolean isHazmat;

    public Order() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Long getPayoutCents() {
        return payoutCents;
    }

    public void setPayoutCents(Long payoutCents) {
        this.payoutCents = payoutCents;
    }

    public Long getWeightLbs() {
        return weightLbs;
    }

    public void setWeightLbs(Long weightLbs) {
        this.weightLbs = weightLbs;
    }

    public Long getVolumeCuft() {
        return volumeCuft;
    }

    public void setVolumeCuft(Long volumeCuft) {
        this.volumeCuft = volumeCuft;
    }

    public String getOrigin() {
        return origin;
    }

    public void setOrigin(String origin) {
        this.origin = origin;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
    }

    public String getPickupDate() {
        return pickupDate;
    }

    public void setPickupDate(String pickupDate) {
        this.pickupDate = pickupDate;
    }

    public String getDeliveryDate() {
        return deliveryDate;
    }

    public void setDeliveryDate(String deliveryDate) {
        this.deliveryDate = deliveryDate;
    }

    public Boolean getIsHazmat() {
        return isHazmat;
    }

    public void setIsHazmat(Boolean isHazmat) {
        this.isHazmat = isHazmat;
    }
}
