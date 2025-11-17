package com.pranavkapoorr.loadbalancer;

import com.pranavkapoorr.mock_bgservicehelpers.TestClient;
import com.pranavkapoorr.loadbalancer.health.HealthMonitor;
import com.pranavkapoorr.loadbalancer.model.BackendService;
import com.pranavkapoorr.loadbalancer.registry.ServiceRegistry;
import com.pranavkapoorr.loadbalancer.strategy.RoundRobinStrategy;
import com.pranavkapoorr.mock_bgservicehelpers.MockBackgroundService;
import org.junit.jupiter.api.*;
import java.io.IOException;
import java.net.ServerSocket;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class LoadBalancerIntegrationTest {

    private final List<MockBackgroundService> mockServices = new ArrayList<>();
    private LoadBalancer loadBalancer;
    private HealthMonitor monitor;

    @AfterEach
    void tearDown() throws Exception {
        if (loadBalancer != null) loadBalancer.close();
        if (monitor != null) monitor.close();
        for (var service : mockServices) {
            service.close();
        }
        mockServices.clear();
    }

    @Test
    void shouldBalanceTrafficAcrossMultipleServices() throws Exception {
        int lbPort = findFreePort();
        var registry = setupServices(3);

        loadBalancer = new LoadBalancer(lbPort, registry, new RoundRobinStrategy());
        loadBalancer.start();

        Set<String> responses = new HashSet<>();
        for (int i = 0; i < 6; i++) {
            responses.add(TestClient.sendMessage("localhost", lbPort, "test"));
        }

        assertEquals(3, responses.size(), "Traffic should have been distributed to all 3 services.");
    }

    @Test
    void shouldHandleConcurrentClients() throws Exception {
        int lbPort = findFreePort();
        var registry = setupServices(5);

        loadBalancer = new LoadBalancer(lbPort, registry, new RoundRobinStrategy());
        loadBalancer.start();

        int clientCount = 50;
        ExecutorService executor = Executors.newFixedThreadPool(clientCount);
        List<String> responses = Collections.synchronizedList(new ArrayList<>());
        for (int i = 0; i < clientCount; i++) {
            executor.submit(() -> {
                try {
                    responses.add(TestClient.sendMessage("localhost", lbPort, "concurrent-test"));
                } catch (Exception e) {
                    fail("A client failed to connect: " + e.getMessage());
                }
            });
        }
        executor.shutdown();
        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "All clients should finish in time.");

        assertEquals(clientCount, responses.size(), "Should have received a response for every client.");
    }

    @Test
    void shouldRemoveAndReAddService_WhenHealthStatusChanges() throws Exception {
        int lbPort = findFreePort();
        var registry = setupServices(2);
        var serviceToFail = mockServices.get(1);

        loadBalancer = new LoadBalancer(lbPort, registry, new RoundRobinStrategy());
        monitor = new HealthMonitor(registry, Duration.ofMillis(100));
        loadBalancer.start();
        monitor.start(Duration.ofMillis(200));

        // Phase 1: Verify traffic is balanced.
        Set<String> responses = new HashSet<>();
        for (int i = 0; i < 4; i++) {
            responses.add(TestClient.sendMessage("localhost", lbPort, "health-check"));
        }
        assertEquals(2, responses.size(), "Traffic should be balanced between 2 services initially.");

        // Phase 2: Simulate a service failure and verify failover.
        System.out.println("--- Simulating service failure for port " + serviceToFail.getServicePort() + " ---");
        serviceToFail.close();
        Thread.sleep(500);

        responses.clear();
        for (int i = 0; i < 4; i++) {
            responses.add(TestClient.sendMessage("localhost", lbPort, "failover-check"));
        }
        assertEquals(1, responses.size(), "Traffic should be routed only to the single healthy service.");
        assertTrue(responses.contains(String.valueOf(mockServices.get(0).getServicePort())), "The remaining service should be the one that was not failed.");

        // Phase 3: Simulate service recovery and verify re-balancing.
        System.out.println("--- Simulating service recovery for port " + serviceToFail.getServicePort() + " ---");
        var recoveredService = new MockBackgroundService(serviceToFail.getServicePort());
        mockServices.set(1, recoveredService);
        recoveredService.start();
        Thread.sleep(500);

        responses.clear();
        for (int i = 0; i < 4; i++) {
            responses.add(TestClient.sendMessage("localhost", lbPort, "recovery-check"));
        }
        assertEquals(2, responses.size(), "Traffic should be balanced again after service recovery.");
    }

    private ServiceRegistry setupServices(int count) throws Exception {
        var registry = new ServiceRegistry();
        for (int i = 1; i <= count; i++) {
            int port = findFreePort();
            var service = new MockBackgroundService(port);
            service.start();
            mockServices.add(service);
            registry.register(new BackendService("svc-" + i, "localhost", port));
        }
        return registry;
    }

    private int findFreePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            socket.setReuseAddress(true);
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new RuntimeException("Could not find a free port.", e);
        }
    }
}