package com.pranavkapoorr.loadbalancer.model;

import java.net.InetSocketAddress;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * immutable backend service that the load balancer can route traffic to.
 */
public final class BackendService {
    // The unique identifier for this service.
    private final String id;
    // The network address (host and port) of the service.
    private final InetSocketAddress address;
    // A thread-safe flag indicating if the service is healthy and reachable.
    private final AtomicBoolean online;

    public BackendService(String id, String host, int port) {
        this.id = Objects.requireNonNull(id, "Service ID cannot be null");
        this.address = new InetSocketAddress(Objects.requireNonNull(host, "Service host cannot be null"), port);
        this.online = new AtomicBoolean(true); // Services are assumed to be online by default.
    }

    /**
     * getter for id
     */
    public String getId() {
        return id;
    }

    /**
     * getter for address
     */
    public InetSocketAddress getAddress() {
        return address;
    }

    /**
     * getter to check status of service
     */
    public boolean isOnline() {
        return online.get();
    }

    /**
     * setter for status of service
     */
    public void setOnline(boolean isOnline) {
        online.set(isOnline);
    }

    @Override
    public String toString() {
        return "BackendService{" +
                "id='" + id + '\'' +
                ", address=" + address +
                ", online=" + online.get() +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BackendService that = (BackendService) o;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}