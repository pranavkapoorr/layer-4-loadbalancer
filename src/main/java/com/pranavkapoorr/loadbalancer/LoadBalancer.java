package com.pranavkapoorr.loadbalancer;

import com.pranavkapoorr.loadbalancer.model.BackendService;
import com.pranavkapoorr.loadbalancer.net.BackendConnectionFactory;
import com.pranavkapoorr.loadbalancer.net.NioEngine;
import com.pranavkapoorr.loadbalancer.registry.ServiceRegistry;
import com.pranavkapoorr.loadbalancer.strategy.LoadBalancerStrategy;
import com.pranavkapoorr.loadbalancer.utils.LBLogger;

import java.io.IOException;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The main entry point for the Layer 4 TCP Load Balancer Application.
 */
public class LoadBalancer implements AutoCloseable {
    // The port the load balancer listens on for incoming client traffic.
    private final int listenPort;
    // The registry that holds the list of available backend services.
    private final ServiceRegistry registry;
    // The strategy used to select the next backend service.
    private final LoadBalancerStrategy strategy;
    // The core non-blocking I/O engine that handles network traffic.
    private NioEngine engine;

    public LoadBalancer(int listenPort, ServiceRegistry registry, LoadBalancerStrategy strategy) {
        this.listenPort = listenPort;
        this.registry = registry;
        this.strategy = strategy;
    }

    /**
     * Starts the load balancer by initializing and binding the NIO engine.
     */
    public void start() {
        try {
            // Initializes the non-blocking I/O engine.
            engine = new NioEngine();
            // Create a supplier that provides the next backend service according to the chosen strategy.
            Supplier<Optional<BackendService>> backendSupplier = () -> strategy.chooseStrategy(registry.getOnlineServices());
            // Create a factory for establishing connections to backend services.
            var factory = new BackendConnectionFactory(backendSupplier);
            // Bind the engine to the listening port and start accepting connections.
            engine.bind(listenPort, factory);
        } catch (IOException e) {
            // Log a critical error if the server fails to start.
            LBLogger.error("Failed to start Load Balancer on port " + listenPort, e);
        }
    }

    /**
     * Gracefully shuts down the load balancer and its I/O engine.
     */
    @Override
    public void close() {
        // Close the engine only if it has been initialized.
        if (engine != null) {
            LBLogger.info("Shutting down Load Balancer...");
            engine.close();
        }
    }
}