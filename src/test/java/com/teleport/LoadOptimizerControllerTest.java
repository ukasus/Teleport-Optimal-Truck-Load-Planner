package com.teleport;

import tools.jackson.databind.ObjectMapper;
import com.teleport.dto.Order;
import com.teleport.dto.OptimizationRequest;
import com.teleport.dto.Truck;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class LoadOptimizerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    public void testOptimizeSampleRequest() throws Exception {
        Truck truck = new Truck("truck-123", 44000, 3000);
        
        Order ord1 = new Order("ord-001", 250000L, 18000, 1200, 
                "Los Angeles, CA", "Dallas, TX", 
                LocalDate.of(2025, 12, 5), LocalDate.of(2025, 12, 9), false);
        
        Order ord2 = new Order("ord-002", 180000L, 12000, 900, 
                "Los Angeles, CA", "Dallas, TX", 
                LocalDate.of(2025, 12, 4), LocalDate.of(2025, 12, 10), false);
        
        Order ord3 = new Order("ord-003", 320000L, 30000, 1800, 
                "Los Angeles, CA", "Dallas, TX", 
                LocalDate.of(2025, 12, 6), LocalDate.of(2025, 12, 8), true);

        OptimizationRequest request = new OptimizationRequest(truck, List.of(ord1, ord2, ord3));

        mockMvc.perform(post("/api/v1/load-optimizer/optimize")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.truck_id").value("truck-123"))
                .andExpect(jsonPath("$.selected_order_ids", containsInAnyOrder("ord-001", "ord-002")))
                .andExpect(jsonPath("$.total_payout_cents").value(430000))
                .andExpect(jsonPath("$.total_weight_lbs").value(30000))
                .andExpect(jsonPath("$.total_volume_cuft").value(2100))
                .andExpect(jsonPath("$.utilization_weight_percent").value(68.18))
                .andExpect(jsonPath("$.utilization_volume_percent").value(70.0));
    }

    @Test
    public void testHazmatIsolation() throws Exception {
        // If we have two hazmat orders that are better than non-hazmat
        Truck truck = new Truck("truck-123", 44000, 3000);
        
        Order ord1 = new Order("ord-001", 100000L, 10000, 1000, "A", "B", LocalDate.now(), LocalDate.now().plusDays(1), false);
        Order ord2 = new Order("ord-002", 500000L, 10000, 1000, "A", "B", LocalDate.now(), LocalDate.now().plusDays(1), true);

        OptimizationRequest request = new OptimizationRequest(truck, List.of(ord1, ord2));

        mockMvc.perform(post("/api/v1/load-optimizer/optimize")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selected_order_ids").value(contains("ord-002")))
                .andExpect(jsonPath("$.total_payout_cents").value(500000));
    }

    @Test
    public void testPayloadTooLarge() throws Exception {
        Truck truck = new Truck("truck-123", 44000, 3000);
        Order ord = new Order("ord", 100L, 100, 100, "A", "B", LocalDate.now(), LocalDate.now().plusDays(1), false);
        
        // 23 orders
        List<Order> orders = new java.util.ArrayList<>();
        for (int i = 0; i < 23; i++) {
            orders.add(ord);
        }

        OptimizationRequest request = new OptimizationRequest(truck, orders);

        mockMvc.perform(post("/api/v1/load-optimizer/optimize")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().is(413));
    }
}
