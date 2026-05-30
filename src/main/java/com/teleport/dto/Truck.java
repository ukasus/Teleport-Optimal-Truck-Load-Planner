package com.teleport.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record Truck(
    @NotBlank
    String id,
    
    @NotNull
    @Min(0)
    Integer maxWeightLbs,
    
    @NotNull
    @Min(0)
    Integer maxVolumeCuft
) {}
