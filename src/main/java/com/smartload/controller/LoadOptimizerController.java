package com.smartload.controller;

import com.smartload.dto.OptimizationRequest;
import com.smartload.dto.OptimizationResponse;
import com.smartload.exception.InvalidInputException;
import com.smartload.service.LoadOptimizationService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for the load optimization API.
 * 
 * <p>This controller handles HTTP requests for optimizing truck loads.
 * It provides proper validation, error handling, and logging for production use.
 * 
 * @author SmartLoad Team
 */
@RestController
@RequestMapping("/api/v1/load-optimizer")
public class LoadOptimizerController {

    private static final Logger logger = LoggerFactory.getLogger(LoadOptimizerController.class);
    
    private final LoadOptimizationService optimizationService;

    public LoadOptimizerController(LoadOptimizationService optimizationService) {
        this.optimizationService = optimizationService;
    }

    /**
     * Optimizes truck load selection based on available orders.
     * 
     * <p>This endpoint receives a truck and a list of orders, then returns the
     * optimal combination that maximizes revenue while respecting all constraints.
     * 
     * @param request the optimization request containing truck and orders
     * @return response with selected orders and metrics
     */
    @PostMapping("/optimize")
    public ResponseEntity<?> optimize(@Valid @RequestBody OptimizationRequest request) {
        logger.info("Received optimization request for truck: {}", 
                   request.getTruck() != null ? request.getTruck().getId() : "null");
        
        try {
            OptimizationResponse response = optimizationService.optimize(
                request.getTruck(),
                request.getOrders()
            );
            
            logger.debug("Optimization successful. Selected {} orders", 
                    response.getSelectedOrderIds().size());
            
            return ResponseEntity.ok(response);
            
        } catch (InvalidInputException e) {
            logger.warn("Invalid input: {}", e.getMessage());
            return buildErrorResponse(HttpStatus.BAD_REQUEST, e.getMessage());
            
        } catch (IllegalArgumentException e) {
            logger.warn("Illegal argument: {}", e.getMessage());
            return buildErrorResponse(HttpStatus.BAD_REQUEST, e.getMessage());
            
        } catch (Exception e) {
            logger.error("Unexpected error during optimization", e);
            return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, 
                                    "An unexpected error occurred. Please try again later.");
        }
    }

    /**
     * Handles validation errors from request body validation.
     * 
     * <p>Spring automatically validates @Valid annotated parameters and throws
     * MethodArgumentNotValidException if validation fails. This handler formats
     * the errors into a user-friendly response.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(
            MethodArgumentNotValidException ex) {
        
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            fieldErrors.put(fieldName, errorMessage);
        });
        
        logger.warn("Validation failed: {}", fieldErrors);
        
        Map<String, Object> response = new HashMap<>();
        response.put("error", "Validation failed");
        response.put("details", fieldErrors);
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    /**
     * Handles InvalidInputException thrown by the service layer.
     */
    @ExceptionHandler(InvalidInputException.class)
    public ResponseEntity<Map<String, String>> handleInvalidInputException(
            InvalidInputException ex) {
        logger.warn("Invalid input exception: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Handles IllegalArgumentException (e.g., too many orders).
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgumentException(
            IllegalArgumentException ex) {
        logger.warn("Illegal argument exception: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /**
     * Generic exception handler for unexpected errors.
     * 
     * <p>In production, we don't expose internal error details to clients
     * for security reasons. We log the full error but return a generic message.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGenericException(Exception ex) {
        logger.error("Unexpected error in controller", ex);
        return buildErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR, 
                                 "An internal error occurred. Please contact support.");
    }

    /**
     * Helper method to build consistent error responses.
     */
    private ResponseEntity<Map<String, String>> buildErrorResponse(HttpStatus status, String message) {
        Map<String, String> error = new HashMap<>();
        error.put("error", message);
        return ResponseEntity.status(status).body(error);
    }
}
