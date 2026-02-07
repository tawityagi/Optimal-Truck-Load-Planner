# SmartLoad Optimization API

A high-performance microservice that solves the optimal truck load planning problem using Dynamic Programming with bitmask optimization. Given a truck's capacity constraints and a list of available orders, the service finds the most profitable combination of compatible orders.

## Features

- **Optimal Load Selection**: Uses Dynamic Programming with bitmask (O(2^n * n)) to find the maximum revenue combination
- **Constraint Validation**: Ensures weight, volume, route compatibility, time windows, and hazmat isolation
- **High Performance**: Optimized for up to 22 orders, completing in < 800ms
- **Stateless Design**: Completely in-memory, no database required
- **Production Ready**: Dockerized, health checks, proper error handling

## Algorithm & Design Decisions

The service uses a **Dynamic Programming with Bitmask** approach to solve this constrained knapsack problem.

### Why Bitmask DP?

For problems with up to 22 orders, bitmask DP is optimal because:
- **Exact Solution**: Guarantees finding the globally optimal solution (not an approximation)
- **Efficient for Small n**: 2^22 = 4M states is manageable in memory (~32MB for long arrays)
- **Fast Lookups**: Bitwise operations are extremely fast (O(1) mask operations)
- **No Heuristics Needed**: Unlike greedy algorithms, we don't need to worry about local optima

### Algorithm Details

- Each bitmask represents a subset of orders (2^22 = 4M states max)
- For each state, we track: max payout, total weight, total volume
- Transitions: try adding each compatible order to existing valid states
- Compatibility checks: same route, same hazmat status, valid time windows

**Time Complexity**: O(2^n * n) where n ≤ 22  
**Space Complexity**: O(2^n)

### Trade-offs & Alternatives Considered

1. **Greedy Algorithm**: Rejected because it can't guarantee optimality for this multi-constraint problem
2. **Branch & Bound**: More complex, similar performance for this problem size
3. **Integer Linear Programming**: Overkill for this scale, would require additional dependencies
4. **Memoization with Recursion**: Less cache-friendly than iterative DP, similar complexity

### Design Choices

- **Integer Cents**: All monetary values use `long` (cents) to avoid floating-point precision issues
- **Pre-computed Compatibility Matrix**: O(n²) upfront cost saves O(n) checks per DP transition
- **Separate Arrays**: Using `maxPayout[]`, `totalWeight[]`, `totalVolume[]` improves cache locality vs. a single object array
- **Early Validation**: Input validation happens before expensive computation
- **Comprehensive Logging**: Performance metrics and error tracking for production debugging

## How to Run

### Prerequisites
- Docker and Docker Compose installed

### Quick Start

```bash
git clone <your-repo>
cd Optimal-Truck-Load-Planner
docker compose up --build
```

The service will be available at `http://localhost:8080`

### Health Check

```bash
curl http://localhost:8080/actuator/health
```

Expected response:
```json
{"status":"UP"}
```

## API Usage

### Endpoint

**POST** `/api/v1/load-optimizer/optimize`

### Example Request

```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d @sample-request.json
```

Or using the provided sample:

```bash
curl -X POST http://localhost:8080/api/v1/load-optimizer/optimize \
  -H "Content-Type: application/json" \
  -d '{
  "truck": {
    "id": "truck-123",
    "max_weight_lbs": 44000,
    "max_volume_cuft": 3000
  },
  "orders": [
    {
      "id": "ord-001",
      "payout_cents": 250000,
      "weight_lbs": 18000,
      "volume_cuft": 1200,
      "origin": "Los Angeles, CA",
      "destination": "Dallas, TX",
      "pickup_date": "2025-12-05",
      "delivery_date": "2025-12-09",
      "is_hazmat": false
    },
    {
      "id": "ord-002",
      "payout_cents": 180000,
      "weight_lbs": 12000,
      "volume_cuft": 900,
      "origin": "Los Angeles, CA",
      "destination": "Dallas, TX",
      "pickup_date": "2025-12-04",
      "delivery_date": "2025-12-10",
      "is_hazmat": false
    }
  ]
}'
```

### Example Response

```json
{
  "truck_id": "truck-123",
  "selected_order_ids": ["ord-001", "ord-002"],
  "total_payout_cents": 430000,
  "total_weight_lbs": 30000,
  "total_volume_cuft": 2100,
  "utilization_weight_percent": 68.18,
  "utilization_volume_percent": 70.0
}
```

## Request/Response Format

### Request Body

- `truck`: Truck object with `id`, `max_weight_lbs`, `max_volume_cuft`
- `orders`: Array of up to 22 orders, each with:
  - `id`: Unique order identifier
  - `payout_cents`: Revenue in cents (integer, not float)
  - `weight_lbs`: Weight in pounds
  - `volume_cuft`: Volume in cubic feet
  - `origin`: Origin city
  - `destination`: Destination city
  - `pickup_date`: ISO date (YYYY-MM-DD)
  - `delivery_date`: ISO date (YYYY-MM-DD)
  - `is_hazmat`: Boolean flag

### Response Body

- `truck_id`: Truck identifier
- `selected_order_ids`: List of selected order IDs
- `total_payout_cents`: Total revenue in cents
- `total_weight_lbs`: Total weight used
- `total_volume_cuft`: Total volume used
- `utilization_weight_percent`: Weight utilization percentage
- `utilization_volume_percent`: Volume utilization percentage

## Constraints & Compatibility Rules

Orders are compatible if:
1. **Same Route**: Identical origin and destination cities
2. **Hazmat Isolation**: All orders must have the same hazmat status (cannot mix hazmat with non-hazmat)
3. **Time Windows**: Valid pickup ≤ delivery dates for all orders
4. **Capacity**: Combined weight ≤ truck max weight, combined volume ≤ truck max volume

## HTTP Status Codes

- `200 OK`: Successful optimization
- `400 Bad Request`: Invalid input (validation errors, too many orders, etc.)
- `413 Payload Too Large`: Request body exceeds size limit
- `500 Internal Server Error`: Unexpected server error

## Performance

- **Tested with**: Up to 22 orders
- **Target Performance**: < 800ms for n=22 orders
- **Algorithm**: Dynamic Programming with bitmask optimization
- **Memory**: In-memory only, no database

## Technology Stack

- **Java 17**: Modern LTS version with good performance and language features
- **Spring Boot 3.2.0**: Industry-standard framework with excellent tooling and ecosystem
- **Maven**: Dependency management and build automation
- **Docker**: Containerization for consistent deployment
- **SLF4J + Logback**: Structured logging (included with Spring Boot)

### Why Spring Boot?

- **Rapid Development**: Auto-configuration reduces boilerplate
- **Production Features**: Built-in health checks, metrics, error handling
- **Validation**: Jakarta Validation API for request validation
- **Testing**: Excellent testing support for unit and integration tests
- **Ecosystem**: Large community and extensive documentation

## Project Structure

```
.
├── src/
│   └── main/
│       ├── java/com/smartload/
│       │   ├── SmartLoadApplication.java
│       │   ├── controller/
│       │   │   └── LoadOptimizerController.java
│       │   ├── service/
│       │   │   └── LoadOptimizationService.java
│       │   └── dto/
│       │       ├── Truck.java
│       │       ├── Order.java
│       │       ├── OptimizationRequest.java
│       │       └── OptimizationResponse.java
│       └── resources/
│           └── application.properties
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── README.md
└── sample-request.json
```

## Development

### Build Locally (without Docker)

```bash
mvn clean package
java -jar target/optimal-truck-load-planner-1.0.0.jar
```

### Run Tests

```bash
mvn test
```

### Code Quality

The codebase follows SOLID principles and includes:
- Comprehensive JavaDoc documentation
- Input validation at multiple layers
- Structured logging for observability
- Custom exception types for better error handling
- Separation of concerns (Controller → Service → Business Logic)

## Error Handling

The service provides clear, actionable error messages:

- **400 Bad Request**: Invalid input (missing fields, invalid dates, etc.)
- **500 Internal Server Error**: Unexpected errors (logged but not exposed to clients)

All errors are logged with appropriate levels (WARN for client errors, ERROR for server issues).

## Future Enhancements

Potential improvements for production:

1. **Caching**: Cache compatibility matrices for frequently seen order sets
2. **Metrics**: Add Micrometer metrics for monitoring (request rate, latency, etc.)
3. **Rate Limiting**: Protect against abuse
4. **Request Size Limits**: Enforce payload size limits
5. **Multi-objective Optimization**: Support trade-offs between revenue and utilization
6. **Approximation Algorithms**: For larger order sets (>22), consider heuristic approaches

## License

This project is part of the SmartLoad optimization platform.
