package com.pranavkapoorr.loadbalancer.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.InputStream;
import java.util.List;

/**
 * holder for configurations from config file
 */
public record Config(
    LoadBalancerConfig loadBalancer,
    HealthCheckConfig healthCheck,
    List<BackendServiceConfig> backendServices) {

    public static Config load() throws Exception {
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        try (InputStream is = Config.class.getResourceAsStream("/config.yml")) {
            return mapper.readValue(is, Config.class);
        }
    }
}
