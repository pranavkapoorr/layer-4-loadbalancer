package com.pranavkapoorr.loadbalancer.registry;

import com.pranavkapoorr.loadbalancer.model.BackendService;
import com.pranavkapoorr.loadbalancer.utils.LBLogger;

import java.util.*;

/**
 * A thread-safe registry class that manages the list of available backend services.
 */
public class ServiceRegistry {

    // Use CopyOnWriteArrayList for thread-safe reads, which is ideal since reads are far more frequent than writes.
    private final List<BackendService> services = new CopyOnWriteArrayList<>();

    /**
     * Registers a new backend service.
     */
    public void register(BackendService service) {
        // Ensure the service is not null.
        Objects.requireNonNull(service);
        // Add the service to the list.
        services.add(service);
        LBLogger.info("Registered new backend service: " + service.getId());
    }

    /**
     * Deregisters a backend service by its id
     */
    public void deregister(String id) {
        // Remove the service if its ID matches.
        services.removeIf(s -> s.getId().equals(id));
        LBLogger.info("Deregistered backend service: " + id);
    }

    /**
     * Returns an immutable list of all registered services, regardless of their online status.
     */
    public List<BackendService> getAllServices() {
        // Return an immutable copy to prevent external modification.
        return List.copyOf(services);
    }

    /**
     * Returns a list of only the services that are currently marked as online.
     */
    public List<BackendService> getOnlineServices() {
        // Filter the list to include only services that are online.
        return services.stream().filter(BackendService::isOnline).toList();
    }
}