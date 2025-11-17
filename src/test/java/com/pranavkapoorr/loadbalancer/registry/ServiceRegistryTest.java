package com.pranavkapoorr.loadbalancer.registry;

import com.pranavkapoorr.loadbalancer.model.BackendService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ServiceRegistryTest {

    private ServiceRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new ServiceRegistry();
    }

    @Test
    void registerShouldAddServiceWhenServiceIsNew() {
        // Given
        var service = new BackendService("svc-1", "localhost", 9001);

        // When
        registry.register(service);

        // Then
        assertEquals(1, registry.getAllServices().size());
        assertTrue(registry.getAllServices().contains(service));
    }

    @Test
    void deregisterShouldRemoveServiceWhenServiceExists() {
        // Given
        var service = new BackendService("svc-1", "localhost", 9001);
        registry.register(service);

        // When
        registry.deregister("svc-1");

        // Then
        assertTrue(registry.getAllServices().isEmpty());
    }

    @Test
    void onlineShouldReturnOnlyGetOnlineServicesServices() {
        // Given
        var onlineService = new BackendService("svc-1", "localhost", 9001);
        var offlineService = new BackendService("svc-2", "localhost", 9002);
        offlineService.setOnline(false);

        registry.register(onlineService);
        registry.register(offlineService);

        // When
        List<BackendService> onlineServices = registry.getOnlineServices();

        // Then
        assertEquals(1, onlineServices.size());
        assertTrue(onlineServices.contains(onlineService));
        assertFalse(onlineServices.contains(offlineService));
    }

    @Test
    void allShouldReturnGetAllServicesServices_RegardlessOfStatus() {
        // Given
        var onlineService = new BackendService("svc-1", "localhost", 9001);
        var offlineService = new BackendService("svc-2", "localhost", 9002);
        offlineService.setOnline(false);

        registry.register(onlineService);
        registry.register(offlineService);

        // When
        List<BackendService> allServices = registry.getAllServices();

        // Then
        assertEquals(2, allServices.size());
        assertTrue(allServices.contains(onlineService));
        assertTrue(allServices.contains(offlineService));
    }
}