package com.pranavkapoorr.loadbalancer.config;

/**
 * holder for Loadbalancer related configuration
 */
public record LoadBalancerConfig(int port, String strategy) {}
