package com.teleport.service;

import com.teleport.dto.Order;
import com.teleport.dto.OptimizationGoal;
import com.teleport.dto.OptimizationRequest;
import com.teleport.dto.OptimizationResponse;
import com.teleport.dto.Truck;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class LoadOptimizerService {

    /**
     * SearchContext groups parameters that remain constant during the recursive descent.
     */
    private record SearchContext(
        List<Order> orders,
        Truck truck,
        OptimizationGoal goal,
        long[] suffixSums
    ) {}

    /**
     * LoadState represents the current accumulation of weight, volume, and revenue.
     * We pass this as separate values in the recursion to avoid object allocation in the hot loop,
     * but we can use it to clarify the interface.
     */
    private record LoadState(
        int weight,
        int volume,
        long payout
    ) {}

    public OptimizationResponse optimize(OptimizationRequest request) {
        Truck truck = request.truck();
        List<Order> orders = request.orders();
        OptimizationGoal goal = request.getGoal();

        if (orders.isEmpty()) {
            return emptyResponse(truck.id());
        }

        Map<String, List<Order>> groups = orders.stream()
                .collect(Collectors.groupingBy(o -> o.origin() + "|" + o.destination() + "|" + o.isHazmat()));

        BestResult overallBest = new BestResult();

        for (List<Order> groupOrders : groups.values()) {
            groupOrders.sort(Comparator.comparing(Order::pickupDate));
            
            long[] suffixSums = calculateSuffixSums(groupOrders);
            SearchContext ctx = new SearchContext(groupOrders, truck, goal, suffixSums);
            
            BestResult groupBest = new BestResult();
            int[] selection = new int[groupOrders.size()];
            
            backtrack(0, new LoadState(0, 0, 0), LocalDate.MAX, 0, selection, ctx, groupBest);

            if (isBetter(groupBest, overallBest, goal, truck)) {
                overallBest = groupBest;
            }
        }

        return buildResponse(truck, overallBest);
    }

    private long[] calculateSuffixSums(List<Order> orders) {
        long[] suffixSums = new long[orders.size() + 1];
        for (int i = orders.size() - 1; i >= 0; i--) {
            suffixSums[i] = suffixSums[i + 1] + orders.get(i).payoutCents();
        }
        return suffixSums;
    }

    /**
     * Refactored backtrack method.
     * 
     * Parameters are now very clean:
     * 1. index: current position in search
     * 2. state: current accumulated weight, volume, and payout
     * 3. minDelivery: earliest delivery date (constraints latest pickup)
     * 4. count/selection: path tracking
     * 5. ctx/best: context and result tracking
     */
    private void backtrack(int index, LoadState state, LocalDate minDelivery, 
                           int count, int[] selection, SearchContext ctx, BestResult best) {
        
        if (index == ctx.orders().size()) {
            if (isBetter(state, best, ctx.goal(), ctx.truck())) {
                updateBest(best, state, count, selection, ctx.orders());
            }
            return;
        }

        // Suffix Sum Pruning
        if (ctx.goal() == OptimizationGoal.REVENUE && state.payout() + ctx.suffixSums()[index] < best.totalPayout) {
            return;
        }

        Order order = ctx.orders().get(index);

        // Branch 1: Include order
        if (state.weight() + order.weightLbs() <= ctx.truck().maxWeightLbs() &&
            state.volume() + order.volumeCuft() <= ctx.truck().maxVolumeCuft() &&
            !order.pickupDate().isAfter(minDelivery)) {
            
            selection[count] = index;
            LocalDate nextMinDelivery = order.deliveryDate().isBefore(minDelivery) ? order.deliveryDate() : minDelivery;
            LoadState nextState = new LoadState(
                state.weight() + order.weightLbs(), 
                state.volume() + order.volumeCuft(), 
                state.payout() + order.payoutCents()
            );
            
            backtrack(index + 1, nextState, nextMinDelivery, count + 1, selection, ctx, best);
        }

        // Branch 2: Skip order
        backtrack(index + 1, state, minDelivery, count, selection, ctx, best);
    }

    private void updateBest(BestResult best, LoadState state, int count, int[] selection, List<Order> orders) {
        best.totalPayout = state.payout();
        best.totalWeight = state.weight();
        best.totalVolume = state.volume();
        best.selectedOrderIds = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            best.selectedOrderIds.add(orders.get(selection[i]).id());
        }
    }

    private boolean isBetter(LoadState state, BestResult best, OptimizationGoal goal, Truck truck) {
        if (best.totalPayout == -1) return true;
        
        if (goal == OptimizationGoal.REVENUE) {
            if (state.payout() > best.totalPayout) return true;
            if (state.payout() == best.totalPayout) return getUtilization(state.weight(), state.volume(), truck) > getUtilization(best.totalWeight, best.totalVolume, truck);
            return false;
        } else {
            double currentUtil = getUtilization(state.weight(), state.volume(), truck);
            double bestUtil = getUtilization(best.totalWeight, best.totalVolume, truck);
            if (currentUtil > bestUtil) return true;
            if (currentUtil == bestUtil) return state.payout() > best.totalPayout;
            return false;
        }
    }

    private boolean isBetter(BestResult current, BestResult best, OptimizationGoal goal, Truck truck) {
        return isBetter(new LoadState(current.totalWeight, current.totalVolume, current.totalPayout), best, goal, truck);
    }

    private double getUtilization(int weight, int volume, Truck truck) {
        return ((double) weight / truck.maxWeightLbs() + (double) volume / truck.maxVolumeCuft()) / 2.0;
    }

    private OptimizationResponse buildResponse(Truck truck, BestResult best) {
        if (best.selectedOrderIds.isEmpty()) return emptyResponse(truck.id());

        double utilWeight = (double) best.totalWeight * 100 / truck.maxWeightLbs();
        double utilVolume = (double) best.totalVolume * 100 / truck.maxVolumeCuft();

        return new OptimizationResponse(
                truck.id(),
                best.selectedOrderIds,
                best.totalPayout,
                best.totalWeight,
                best.totalVolume,
                Math.round(utilWeight * 100.0) / 100.0,
                Math.round(utilVolume * 100.0) / 100.0
        );
    }

    private OptimizationResponse emptyResponse(String truckId) {
        return new OptimizationResponse(truckId, Collections.emptyList(), 0, 0, 0, 0.0, 0.0);
    }

    private static class BestResult {
        long totalPayout = -1;
        int totalWeight = 0;
        int totalVolume = 0;
        List<String> selectedOrderIds = new ArrayList<>();
    }
}
