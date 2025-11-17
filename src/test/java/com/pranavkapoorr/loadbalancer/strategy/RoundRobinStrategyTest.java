package com.pranavkapoorr.loadbalancer.strategy;

import com.pranavkapoorr.loadbalancer.model.BackendService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RoundRobinStrategyTest {

    @Test
    void choose_Strategy_ShouldCycleThroughCandidates_WhenCalledMultipleTimes() {
        // Given
        var strategy = new RoundRobinStrategy();
        var service1 = new BackendService("svc-1", "localhost", 9001);
        var service2 = new BackendService("svc-2", "localhost", 9002);
        var service3 = new BackendService("svc-3", "localhost", 9003);
        var candidates = List.of(service1, service2, service3);

        // When & Then
        Optional<BackendService> chosen1 = strategy.chooseStrategy(candidates);
        assertTrue(chosen1.isPresent());
        assertEquals(service1, chosen1.get());

        Optional<BackendService> chosen2 = strategy.chooseStrategy(candidates);
        assertTrue(chosen2.isPresent());
        assertEquals(service2, chosen2.get());

        Optional<BackendService> chosen3 = strategy.chooseStrategy(candidates);
        assertTrue(chosen3.isPresent());
        assertEquals(service3, chosen3.get());

        // Wrap around
        Optional<BackendService> chosen4 = strategy.chooseStrategy(candidates);
        assertTrue(chosen4.isPresent());
        assertEquals(service1, chosen4.get());
    }

    @Test
    void choose_Strategy_ShouldReturnEmpty_WhenCandidateListIsEmpty() {
        // Given
        var strategy = new RoundRobinStrategy();
        var candidates = List.<BackendService>of();

        // When
        Optional<BackendService> chosen = strategy.chooseStrategy(candidates);

        // Then
        assertTrue(chosen.isEmpty());
    }

    @Test
    void choose_Strategy_ShouldReturnEmpty_WhenCandidateListIsNull() {
        // Given
        var strategy = new RoundRobinStrategy();

        // When
        Optional<BackendService> chosen = strategy.chooseStrategy(null);

        // Then
        assertTrue(chosen.isEmpty());
    }
}