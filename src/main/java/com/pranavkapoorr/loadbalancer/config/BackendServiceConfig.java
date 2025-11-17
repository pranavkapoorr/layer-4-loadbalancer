package com.pranavkapoorr.loadbalancer.config;

/**
 * holder for backendservice related configuration
 */
public record BackendServiceConfig(String id, String host, int port) {}
