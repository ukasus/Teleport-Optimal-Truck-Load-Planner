package com.teleport.dto;

import java.util.List;

public record OptimizationResponse(
    String truckId,
    List<String> selectedOrderIds,
    long totalPayoutCents,
    int totalWeightLbs,
    int totalVolumeCuft,
    double utilizationWeightPercent,
    double utilizationVolumePercent
) {}
