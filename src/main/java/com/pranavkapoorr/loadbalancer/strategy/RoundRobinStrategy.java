package com.pranavkapoorr.loadbalancer.strategy;

import com.pranavkapoorr.loadbalancer.model.BackendService;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A load balancing strategy that cycles through backend services in a sequential, round-robin fashion.
 */
public class RoundRobinStrategy implements LoadBalancerStrategy {

    // Use an AtomicInteger to ensure thread-safe index incrementing.
    private final AtomicInteger index = new AtomicInteger(0);

    /**
     * Chooses the next service in the list, wrapping around to the beginning if necessary.
     */
    @Override
    public Optional<BackendService> chooseStrategy(List<BackendService> candidates) {
        // Return empty if there are no candidates to choose from.
        if (candidates == null || candidates.isEmpty()) {
            return Optional.empty();
        }
        // Calculate the next index using modulo arithmetic to ensure it wraps around.
        int i = Math.floorMod(index.getAndIncrement(), candidates.size());
        // Return the service at the calculated index.
        return Optional.of(candidates.get(i));
    }
}