package com.pranavkapoorr.loadbalancer.strategy;

import com.pranavkapoorr.loadbalancer.model.BackendService;

import java.util.List;
import java.util.Optional;

/**
 * An interface that defines the contract for a load balancing strategy.
 */
@FunctionalInterface
public interface LoadBalancerStrategy {

    /**
     * Chooses the next backend service from a list of available candidates.
     */
    Optional<BackendService> chooseStrategy(List<BackendService> candidates);
}