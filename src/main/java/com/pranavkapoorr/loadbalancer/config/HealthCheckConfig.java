package com.pranavkapoorr.loadbalancer.config;

/**
 * holder for HealthCheck related configuration
 */
public record HealthCheckConfig(long pingTimeoutMs, long monitorIntervalSec) {}
