package com.teleport.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record OptimizationRequest(
    @NotNull
    @Valid
    Truck truck,
    
    @NotNull
    @Size(max = 25)
    @Valid
    List<Order> orders,

    OptimizationGoal optimizationGoal
) {
    public OptimizationRequest(Truck truck, List<Order> orders) {
        this(truck, orders, OptimizationGoal.REVENUE);
    }

    public OptimizationGoal getGoal() {
        return optimizationGoal != null ? optimizationGoal : OptimizationGoal.REVENUE;
    }
}
