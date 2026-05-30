# SmartLoad Optimization API

This service provides an endpoint to optimize truck loads by selecting the best combination of orders to maximize revenue while respecting weight, volume, hazmat isolation, and route compatibility constraints.

## How to run

```bash
git clone git@github.com:ukasus/Teleport-Optimal-Truck-Load-Planner.git
cd Teleport-Optimal-Truck-Load-Planner
docker compose up --build
# → Service will be available at http://localhost:8080
```

## Health check

```bash
curl http://localhost:8080/actuator/health
```

## Example request

```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
-H "Content-Type: application/json" \
-d @sample-request.json
```

## Algorithm & Performance
- The optimization uses a backtracking algorithm with pruning to find the global optimum.
- It groups orders by lane (origin/destination) and hazmat status to reduce the search space.
- Designed to handle up to 22 orders within 2 seconds.
- **Bonus**: The service is stateless, allowing for horizontal scaling. Caching can be implemented at the lane level or using memoization on the `(index, weight, volume, min_delivery)` state to further optimize repetitive requests.
- Handles money using 64-bit integer cents to avoid floating-point errors.

## Constraints Handled
1. **Weight & Volume**: Ensures selected orders do not exceed truck capacity.
2. **Hazmat Isolation**: Hazmat orders are never mixed with non-hazmat orders.
3. **Route Compatibility**: All selected orders must share the same origin and destination.
4. **Time Window**: Ensures `max(pickup_date) <= min(delivery_date)` for the selected subset.
