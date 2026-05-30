package com.teleport.controller;

import com.teleport.dto.OptimizationRequest;
import com.teleport.dto.OptimizationResponse;
import com.teleport.service.LoadOptimizerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/load-optimizer")
public class LoadOptimizerController {

    private final LoadOptimizerService loadOptimizerService;

    public LoadOptimizerController(LoadOptimizerService loadOptimizerService) {
        this.loadOptimizerService = loadOptimizerService;
    }

    @PostMapping("/optimize")
    public ResponseEntity<OptimizationResponse> optimize(@Valid @RequestBody OptimizationRequest request) {
        // Size check for "Payload Too Large" (413)
        if (request.orders().size() > 22) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).build();
        }
        
        OptimizationResponse response = loadOptimizerService.optimize(request);
        return ResponseEntity.ok(response);
    }
}
