package com.smartload.service;

import com.smartload.dto.Order;
import com.smartload.dto.Truck;
import com.smartload.dto.OptimizationResponse;
import com.smartload.exception.InvalidInputException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Service responsible for optimizing truck load selection.
 * 
 * <p>This service solves the knapsack problem with multiple constraints:
 * <ul>
 *   <li>Weight and volume capacity limits</li>
 *   <li>Route compatibility (same origin → destination)</li>
 *   <li>Hazmat isolation (cannot mix hazmat with non-hazmat)</li>
 *   <li>Time window validation</li>
 * </ul>
 * 
 * <p>The algorithm uses Dynamic Programming with bitmask optimization, which is
 * efficient for problems with up to 22 orders (2^22 = 4M states). Each bitmask
 * represents a subset of orders, and we track the maximum payout achievable
 * for each subset while respecting all constraints.
 * 
 * <p><strong>Time Complexity:</strong> O(2^n * n) where n is the number of orders
 * <p><strong>Space Complexity:</strong> O(2^n)
 * 
 * @author SmartLoad Team
 */
@Service
public class LoadOptimizationService {

    private static final Logger logger = LoggerFactory.getLogger(LoadOptimizationService.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    
    // Maximum orders we can handle efficiently with bitmask DP
    // 2^22 = 4,194,304 states, which is manageable in memory
    private static final int MAX_ORDERS = 22;
    
    // Sentinel value to mark invalid DP states
    private static final long INVALID_STATE = -1L;

    /**
     * Finds the optimal combination of orders that maximizes revenue while respecting
     * all capacity and compatibility constraints.
     * 
     * @param truck the truck with capacity constraints
     * @param orders list of available orders to choose from
     * @return optimization response with selected orders and metrics
     * @throws InvalidInputException if input validation fails
     */
    public OptimizationResponse optimize(Truck truck, List<Order> orders) {
        long startTime = System.currentTimeMillis();
        
        logger.info("Starting optimization for truck {} with {} orders", 
                   truck.getId(), orders != null ? orders.size() : 0);

        // Early return for empty input
        if (orders == null || orders.isEmpty()) {
            logger.warn("No orders provided for truck {}", truck.getId());
            return createEmptyResponse(truck.getId(), truck.getMaxWeightLbs(), truck.getMaxVolumeCuft());
        }

        // Validate order count to prevent excessive memory usage
        if (orders.size() > MAX_ORDERS) {
            String errorMsg = String.format("Too many orders: %d (maximum %d allowed)", 
                                          orders.size(), MAX_ORDERS);
            logger.error(errorMsg);
            throw new InvalidInputException(errorMsg);
        }

        // Validate truck capacity
        if (truck.getMaxWeightLbs() <= 0 || truck.getMaxVolumeCuft() <= 0) {
            String errorMsg = "Truck capacity must be positive";
            logger.error("{}: weight={}, volume={}", errorMsg, 
                        truck.getMaxWeightLbs(), truck.getMaxVolumeCuft());
            throw new InvalidInputException(errorMsg);
        }

        int numOrders = orders.size();
        int totalStates = 1 << numOrders; // 2^numOrders
        
        logger.debug("Processing {} orders, {} possible combinations", numOrders, totalStates);

        // DP arrays: for each state (bitmask), track the best solution
        // We use separate arrays for clarity and cache locality
        long[] maxPayout = new long[totalStates];
        long[] totalWeight = new long[totalStates];
        long[] totalVolume = new long[totalStates];

        // Initialize all states as invalid, except the empty set
        initializeDpArrays(maxPayout, totalWeight, totalVolume, totalStates);

        // Pre-compute compatibility matrix to avoid redundant checks
        // This is O(n^2) but saves us O(n) checks per DP transition
        boolean[][] compatibilityMatrix = buildCompatibilityMatrix(orders);
        logger.debug("Compatibility matrix built");

        // Main DP loop: explore all possible combinations
        solveWithDynamicProgramming(truck, orders, maxPayout, totalWeight, totalVolume, 
                                   compatibilityMatrix, numOrders, totalStates);

        // Find the best solution among all valid states
        int bestMask = findBestSolution(maxPayout, totalStates);
        long bestPayout = bestMask >= 0 ? maxPayout[bestMask] : 0;

        // Reconstruct the solution
        List<String> selectedOrderIds = reconstructSolution(bestMask, orders, numOrders);

        long duration = System.currentTimeMillis() - startTime;
        logger.info("Optimization completed in {}ms. Selected {} orders, total payout: {} cents", 
                   duration, selectedOrderIds.size(), bestPayout);

        return new OptimizationResponse(
            truck.getId(),
            selectedOrderIds,
            bestPayout,
            bestMask >= 0 ? totalWeight[bestMask] : 0L,
            bestMask >= 0 ? totalVolume[bestMask] : 0L,
            truck.getMaxWeightLbs(),
            truck.getMaxVolumeCuft()
        );
    }

    /**
     * Initializes DP arrays. All states start as invalid except the empty set (mask = 0).
     */
    private void initializeDpArrays(long[] maxPayout, long[] totalWeight, long[] totalVolume, int totalStates) {
        for (int i = 1; i < totalStates; i++) {
            maxPayout[i] = INVALID_STATE;
        }
        // Empty set is always valid with 0 payout, weight, and volume
        maxPayout[0] = 0;
        totalWeight[0] = 0;
        totalVolume[0] = 0;
    }

    /**
     * Builds a compatibility matrix where compatible[i][j] = true if orders i and j can be together.
     * 
     * <p>This matrix is symmetric (if i is compatible with j, then j is compatible with i)
     * and reflexive (each order is compatible with itself).
     * 
     * @param orders list of orders to check compatibility for
     * @return n×n boolean matrix of compatibility
     */
    private boolean[][] buildCompatibilityMatrix(List<Order> orders) {
        int n = orders.size();
        boolean[][] compatible = new boolean[n][n];

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                if (i == j) {
                    // An order is always compatible with itself
                    compatible[i][j] = true;
                } else {
                    // Check pairwise compatibility
                    compatible[i][j] = areOrdersCompatible(orders.get(i), orders.get(j));
                }
            }
        }

        return compatible;
    }

    /**
     * Main DP algorithm: for each valid state, try adding each compatible order.
     * 
     * <p>The key insight is that we only need to consider states that are already valid.
     * When adding an order to a state, we check:
     * <ol>
     *   <li>Is the order already in this state? (skip if yes)</li>
     *   <li>Is the order compatible with all orders in the current state?</li>
     *   <li>Does adding this order exceed capacity constraints?</li>
     *   <li>Does this give us a better payout than we've seen for the new state?</li>
     * </ol>
     */
    private void solveWithDynamicProgramming(Truck truck, List<Order> orders, 
                                            long[] maxPayout, long[] totalWeight, long[] totalVolume,
                                            boolean[][] compatibilityMatrix, 
                                            int numOrders, int totalStates) {
        for (int currentMask = 0; currentMask < totalStates; currentMask++) {
            // Skip invalid states (they can't be extended)
            if (maxPayout[currentMask] == INVALID_STATE) {
                continue;
            }

            // Try adding each order to the current state
            for (int orderIndex = 0; orderIndex < numOrders; orderIndex++) {
                int newMask = currentMask | (1 << orderIndex);
                
                // Skip if this order is already in the current state
                if (newMask == currentMask) {
                    continue;
                }

                // Check compatibility: new order must be compatible with ALL orders in current state
                if (!isCompatibleWithMask(orderIndex, currentMask, compatibilityMatrix)) {
                    continue;
                }

                // Calculate new totals if we add this order
                Order order = orders.get(orderIndex);
                long newWeight = totalWeight[currentMask] + order.getWeightLbs();
                long newVolume = totalVolume[currentMask] + order.getVolumeCuft();

                // Check capacity constraints
                if (newWeight > truck.getMaxWeightLbs() || newVolume > truck.getMaxVolumeCuft()) {
                    continue; // This combination exceeds capacity
                }

                // Update if this gives us a better payout
                long newPayout = maxPayout[currentMask] + order.getPayoutCents();
                if (newPayout > maxPayout[newMask] || maxPayout[newMask] == INVALID_STATE) {
                    maxPayout[newMask] = newPayout;
                    totalWeight[newMask] = newWeight;
                    totalVolume[newMask] = newVolume;
                }
            }
        }
    }

    /**
     * Checks if an order is compatible with all orders in a given state (bitmask).
     * 
     * @param orderIndex the index of the order to check
     * @param mask the bitmask representing the current state
     * @param compatibilityMatrix pre-computed compatibility matrix
     * @return true if the order is compatible with all orders in the mask
     */
    private boolean isCompatibleWithMask(int orderIndex, int mask, boolean[][] compatibilityMatrix) {
        for (int j = 0; j < compatibilityMatrix.length; j++) {
            // Check if order j is in the current state
            if ((mask & (1 << j)) != 0) {
                // Order j is in the mask, verify orderIndex is compatible with j
                if (!compatibilityMatrix[orderIndex][j]) {
                    return false; // Found an incompatible pair
                }
            }
        }
        return true; // Compatible with all orders in the mask
    }

    /**
     * Checks if two orders are compatible based on business rules.
     * 
     * <p>Two orders are compatible if:
     * <ol>
     *   <li>They share the same route (origin → destination)</li>
     *   <li>They have the same hazmat status (cannot mix hazmat with non-hazmat)</li>
     *   <li>They have valid time windows (pickup ≤ delivery for each)</li>
     * </ol>
     * 
     * <p>Note: For same-route orders, we allow flexible sequencing of pickups and deliveries,
     * so overlapping time windows are acceptable. The driver can pick up orders in any
     * sequence and deliver them in any sequence, as long as each order is picked up before
     * it's delivered.
     * 
     * @param order1 first order to check
     * @param order2 second order to check
     * @return true if orders are compatible, false otherwise
     */
    private boolean areOrdersCompatible(Order order1, Order order2) {
        // Route compatibility: must have identical origin and destination
        // This ensures they can be part of the same multi-stop route
        if (!order1.getOrigin().equals(order2.getOrigin()) || 
            !order1.getDestination().equals(order2.getDestination())) {
            return false;
        }

        // Hazmat isolation: cannot mix hazmat with non-hazmat orders
        // This is a safety requirement - hazmat materials require special handling
        if (order1.getIsHazmat() != order2.getIsHazmat()) {
            return false;
        }

        // Time window validation
        try {
            LocalDate pickup1 = parseDate(order1.getPickupDate(), "pickup", order1.getId());
            LocalDate delivery1 = parseDate(order1.getDeliveryDate(), "delivery", order1.getId());
            LocalDate pickup2 = parseDate(order2.getPickupDate(), "pickup", order2.getId());
            LocalDate delivery2 = parseDate(order2.getDeliveryDate(), "delivery", order2.getId());

            // Basic validation: pickup date must be before or equal to delivery date
            if (pickup1.isAfter(delivery1) || pickup2.isAfter(delivery2)) {
                logger.warn("Invalid time window for order: pickup after delivery");
                return false;
            }

            // For same-route multi-stop, time windows are compatible if they're valid.
            // The driver can sequence pickups and deliveries flexibly:
            // - If windows don't overlap: pickup1 → deliver1 → pickup2 → deliver2
            // - If windows overlap: pickup1 → pickup2 → deliver1 → deliver2 (or any valid sequence)
            // Since both orders share the same route, we can always find a valid sequence.
            return true;
            
        } catch (DateTimeParseException e) {
            logger.warn("Invalid date format in order compatibility check: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Parses a date string with proper error handling.
     */
    private LocalDate parseDate(String dateStr, String dateType, String orderId) {
        try {
            return LocalDate.parse(dateStr, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            logger.error("Invalid {} date format for order {}: {}", dateType, orderId, dateStr);
            throw new InvalidInputException(
                String.format("Invalid %s date format for order %s: %s", dateType, orderId, dateStr), e);
        }
    }

    /**
     * Finds the state (bitmask) with the maximum payout among all valid states.
     * 
     * @param maxPayout array of payouts for each state
     * @param totalStates total number of states
     * @return the bitmask of the best solution, or -1 if no valid solution exists
     */
    private int findBestSolution(long[] maxPayout, int totalStates) {
        long bestPayout = INVALID_STATE;
        int bestMask = -1;
        
        for (int mask = 0; mask < totalStates; mask++) {
            // Only consider valid states (payout >= 0)
            if (maxPayout[mask] >= 0 && maxPayout[mask] > bestPayout) {
                bestPayout = maxPayout[mask];
                bestMask = mask;
            }
        }
        
        // If no valid combination found (all incompatible or exceed capacity), return empty set
        if (bestMask < 0) {
            logger.info("No valid combination found - returning empty solution");
            return 0; // Empty set
        }
        
        return bestMask;
    }

    /**
     * Reconstructs the list of selected order IDs from the best bitmask.
     * 
     * @param bestMask the bitmask representing the best solution
     * @param orders the original list of orders
     * @param numOrders number of orders
     * @return list of selected order IDs
     */
    private List<String> reconstructSolution(int bestMask, List<Order> orders, int numOrders) {
        List<String> selectedOrderIds = new ArrayList<>();
        
        for (int i = 0; i < numOrders; i++) {
            if ((bestMask & (1 << i)) != 0) {
                selectedOrderIds.add(orders.get(i).getId());
            }
        }
        
        return selectedOrderIds;
    }

    /**
     * Creates an empty response when no orders are provided or no valid combination exists.
     */
    private OptimizationResponse createEmptyResponse(String truckId, Long maxWeight, Long maxVolume) {
        return new OptimizationResponse(
            truckId,
            new ArrayList<>(),
            0L,
            0L,
            0L,
            maxWeight,
            maxVolume
        );
    }
}
