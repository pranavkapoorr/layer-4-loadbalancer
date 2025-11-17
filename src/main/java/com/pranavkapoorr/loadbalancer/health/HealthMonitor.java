package com.pranavkapoorr.loadbalancer.health;

import com.pranavkapoorr.loadbalancer.model.BackendService;
import com.pranavkapoorr.loadbalancer.registry.ServiceRegistry;
import com.pranavkapoorr.loadbalancer.utils.LBLogger;

import java.io.IOException;
import java.net.Socket;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * A background service that periodically checks the health of all registered backend services.
 */
public class HealthMonitor implements AutoCloseable {
    // The registry containing the services to monitor.
    private final ServiceRegistry registry;
    // The connection timeout for a health check ping.
    private final Duration timeout;
    // The scheduler that runs the periodic health checks.
    private final ScheduledExecutorService scheduler;

    public HealthMonitor(ServiceRegistry registry, Duration timeout) {
        this.registry = Objects.requireNonNull(registry);
        this.timeout = Objects.requireNonNull(timeout);
        this.scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    /**
     * Starts the periodic health checks with intervals provided
     */
    public void start(Duration interval) {
        // Schedule the health check task to run at a fixed rate.
        scheduler.scheduleAtFixedRate(this::runHealthCheck, 0, interval.toMillis(), TimeUnit.MILLISECONDS);
        LBLogger.info("Health monitor started with an interval of " + interval.toSeconds() + " seconds.");
    }

    /**
     * health check run for a service.
     */
    private void runHealthCheck() {
        LBLogger.info("Running health checks...");
        // Iterate over a copy of the services to avoid concurrency issues.
        for (BackendService service : registry.getAllServices()) {
            // Ping the service to check its health.
            boolean isCurrentlyOnline = ping(service);
            // Get the previous state.
            boolean wasPreviouslyOnline = service.isOnline();
            // Update the service's online status.
            service.setOnline(isCurrentlyOnline);

            // Log a message only if the status has changed.
            if (wasPreviouslyOnline && !isCurrentlyOnline) {
                LBLogger.warn("Health check failed for " + service.getId() + ". Service is now OFFLINE.");
            } else if (!wasPreviouslyOnline && isCurrentlyOnline) {
                LBLogger.info("Service " + service.getId() + " is back ONLINE.");
            }
        }
    }

    /**
     * Pings a backend service by attempting to open a socket connection and hence checking if its online or offline
     */
    private boolean ping(BackendService service) {
        // Try-with-resources ensures the socket is always closed.
        try (Socket socket = new Socket()) {
            // Attempt to connect with the specified timeout.
            socket.connect(service.getAddress(), (int) timeout.toMillis());
            // If the connection succeeds, the service is online.
            return true;
        } catch (IOException e) {
            // If the connection fails, the service is offline.
            return false;
        }
    }

    /**
     * Stops the health monitor and shuts down its scheduler.
     */
    @Override
    public void close() {
        LBLogger.info("Shutting down Health Monitor...");
        // Immediately shut down the scheduler, interrupting any running tasks.
        scheduler.shutdownNow();
    }
}