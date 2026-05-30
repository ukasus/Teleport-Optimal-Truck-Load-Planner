package com.teleport.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record Order(
    @NotBlank
    String id,
    
    @NotNull
    @Min(0)
    Long payoutCents,
    
    @NotNull
    @Min(0)
    Integer weightLbs,
    
    @NotNull
    @Min(0)
    Integer volumeCuft,
    
    @NotBlank
    String origin,
    
    @NotBlank
    String destination,
    
    @NotNull
    LocalDate pickupDate,
    
    @NotNull
    LocalDate deliveryDate,
    
    boolean isHazmat
) {}
