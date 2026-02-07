package com.smartload.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request DTO for the load optimization endpoint.
 * 
 * <p>Contains the truck information and list of available orders.
 * The service will find the optimal combination of orders that maximizes
 * revenue while respecting all constraints.
 */
public class OptimizationRequest {
    @NotNull(message = "Truck is required")
    @Valid
    private Truck truck;

    @NotNull(message = "Orders list is required")
    @Size(max = 22, message = "Maximum 22 orders allowed")
    @Valid
    private List<Order> orders;

    public OptimizationRequest() {
    }

    public Truck getTruck() {
        return truck;
    }

    public void setTruck(Truck truck) {
        this.truck = truck;
    }

    public List<Order> getOrders() {
        return orders;
    }

    public void setOrders(List<Order> orders) {
        this.orders = orders;
    }
}
