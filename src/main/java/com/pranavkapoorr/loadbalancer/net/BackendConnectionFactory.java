package com.pranavkapoorr.loadbalancer.net;

import com.pranavkapoorr.loadbalancer.model.BackendService;
import com.pranavkapoorr.loadbalancer.utils.LBLogger;

import java.io.IOException;
import java.nio.channels.SocketChannel;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * This class is responsible for creating connections to backend services.
 * It uses a supplier to get the next backend and has built-in retry logic.
 */
public class BackendConnectionFactory implements NioEngine.ConnectionFactory {
    // A function that provides the next backend service.
    private final Supplier<Optional<BackendService>> backendSupplier;
    // The maximum number of times to retry connecting to different backends.
    private static final int MAX_RETRIES = 3;

    /**
     * Constructs a new factory using supplier that provides the next backend service.
     */
    public BackendConnectionFactory(Supplier<Optional<BackendService>> backendSupplier) {
        this.backendSupplier = backendSupplier;
    }

    /**
     * This function attempts to connect to a backend service chosen by the load balancing strategy.
     * @param client The incoming client connection (used for logging/context).
     * @return A connected SocketChannel to the backend, or null if no connection could be established.
     */
    @Override
    public SocketChannel connectToBackend(SocketChannel client) {
        // Try to connect to a backend up to MAX_RETRIES times.
        for (int i = 0; i < MAX_RETRIES; i++) {
            // Get the next backend service from the supplier.
            Optional<BackendService> chosen = backendSupplier.get();
            // If no backend is available (e.g., all are offline), stop trying.
            if (chosen.isEmpty()) {
                LBLogger.warn("No backend services available to handle connection from " + getRemoteAddress(client));
                return null;
            }

            var backend = chosen.get();
            try {
                // Attempt to open a blocking connection to the backend.
                SocketChannel backendChannel = SocketChannel.open();
                backendChannel.configureBlocking(true);
                backendChannel.connect(backend.getAddress());
                LBLogger.info("Successfully connected client " + getRemoteAddress(client) + " to backend " + backend.getId());
                // Switch back to non-blocking mode for the NIO engine.
                backendChannel.configureBlocking(false);
                return backendChannel;
            } catch (IOException e) {
                // If the connection fails, log a warning and mark the service as offline.
                LBLogger.warn("Failed to connect to backend " + backend.getId() + ". Marking as offline. Reason: " + e.getMessage());
                backend.setOnline(false);
                // Continue the loop to try the next backend.
            }
        }

        // If all retries fail, log a final error.
        LBLogger.error("Failed to connect to any backend service after " + MAX_RETRIES + " attempts for client " + getRemoteAddress(client), null);
        return null;
    }

    /**
     * getter of the remote address of a channel for logging purposes.
     */
    private String getRemoteAddress(SocketChannel channel) {
        try {
            return channel.getRemoteAddress().toString();
        } catch (IOException e) {
            return "[unknown address]";
        }
    }
}