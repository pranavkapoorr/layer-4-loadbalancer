package com.pranavkapoorr.loadbalancer.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BackendServiceTest {

    @Test
    void shouldReturnTrueWhenIdsAreTheSame() {
        // Given
        var service1 = new BackendService("svc-1", "localhost", 9001);
        var service2 = new BackendService("svc-1", "localhost", 9002); // Same ID, different port

        // Then
        assertEquals(service1, service2);
    }

    @Test
    void shouldReturnFalseWhenIdsAreDifferent() {
        // Given
        var service1 = new BackendService("svc-1", "localhost", 9001);
        var service2 = new BackendService("svc-2", "localhost", 9001); // Different ID, same port

        // Then
        assertNotEquals(service1, service2);
    }

    @Test
    void hashCodeShouldBeTheSameWhenIdsAreTheSame() {
        // Given
        var service1 = new BackendService("svc-1", "localhost", 9001);
        var service2 = new BackendService("svc-1", "localhost", 9002); // Same ID, different port

        // Then
        assertEquals(service1.hashCode(), service2.hashCode());
    }

    @Test
    void isOnlineShouldBeTrueByDefault() {
        // Given
        var service = new BackendService("svc-1", "localhost", 9001);

        // Then
        assertTrue(service.isOnline());
    }

    @Test
    void setOnlineShouldUpdateTheStatus() {
        // Given
        var service = new BackendService("svc-1", "localhost", 9001);

        // When
        service.setOnline(false);

        // Then
        assertFalse(service.isOnline());
    }
}