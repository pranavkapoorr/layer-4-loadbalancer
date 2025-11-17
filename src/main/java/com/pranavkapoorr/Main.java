package com.pranavkapoorr;

import com.pranavkapoorr.loadbalancer.LoadBalancer;
import com.pranavkapoorr.loadbalancer.config.Config;
import com.pranavkapoorr.loadbalancer.health.HealthMonitor;
import com.pranavkapoorr.loadbalancer.model.BackendService;
import com.pranavkapoorr.loadbalancer.registry.ServiceRegistry;
import com.pranavkapoorr.loadbalancer.strategy.LoadBalancerStrategy;
import com.pranavkapoorr.loadbalancer.strategy.RoundRobinStrategy;

import java.time.Duration;

public class Main {
    public static void main(String[] args) throws Exception {
        // Load configuration from config.yml
        Config config = Config.load();

        var registry = new ServiceRegistry();

        // Register backend services based on the config
        for (var serviceConfig : config.backendServices()) {
            registry.register(new BackendService(serviceConfig.id(), serviceConfig.host(), serviceConfig.port()));
        }

        // Choose strategy from config
        LoadBalancerStrategy strategy = getStrategy(config.loadBalancer().strategy());

        // Create and start the load balancer
        var loadBalancer = new LoadBalancer(config.loadBalancer().port(), registry, strategy);

        // Create and start the health monitor
        Duration pingTimeout = Duration.ofMillis(config.healthCheck().pingTimeoutMs());
        Duration healthMonitorInterval = Duration.ofSeconds(config.healthCheck().monitorIntervalSec());
        var monitor = new HealthMonitor(registry, pingTimeout);

        monitor.start(healthMonitorInterval);

        // Add a shutdown hook to gracefully close resources
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            loadBalancer.close();
            monitor.close();
        }));

        loadBalancer.start();
    }

    private static LoadBalancerStrategy getStrategy(String strategyName) {
        if ("ROUND_ROBIN".equalsIgnoreCase(strategyName)) {
            return new RoundRobinStrategy();
        }
        // Add other strategies here as needed
        throw new IllegalArgumentException("Unknown load balancing strategy: " + strategyName);
    }
}