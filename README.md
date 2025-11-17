# Layer 4 Load Balancer

This project is a simple, software-based Layer 4 (TCP) load balancer written in Java. It is designed to accept traffic from multiple clients and distribute it across a pool of backend services. It includes features for health checking, dynamic configuration, and graceful failover.

## Core Features

This load balancer implements the following key capabilities:

-   **Accepts Traffic from Many Clients**: Built on a non-blocking I/O (NIO) engine, the load balancer can handle a high number of concurrent client connections efficiently with a small number of threads.
-   **Balances Traffic Across Multiple Backend Services**: It distributes incoming traffic across a configurable list of backend services. The default strategy is Round Robin, but the design allows for other strategies to be easily added.
-   **Removes Services from Operation**: A background health monitor periodically checks the status of each backend service. If a service fails to respond, it is automatically and temporarily removed from the load balancing pool until it becomes healthy again.
-   **Configuration-Driven**: All major settings (load balancer port, backend services, health check timings) are managed externally in a `config.yml` file, allowing for easy changes without recompiling the code.
-   **Clean, Professional Design**: The project follows modern Java best practices, including a clear package-by-feature structure, dependency management with Maven, and a comprehensive suite of unit and integration tests.

## Project Structure

The project is organized into logical packages to ensure a clean separation of concerns:

-   `com.pranavkapoorr.loadbalancer`: The main entry point and `LoadBalancer` class.
-   `com.pranavkapoorr.loadbalancer.config`: Handles loading the `config.yml` file.
-   `com.pranavkapoorr.loadbalancer.health`: Contains the `HealthMonitor` for checking backend service status.
-   `com.pranavkapoorr.loadbalancer.model`: Data models, such as `BackendService`.
-   `com.pranavkapoorr.loadbalancer.net`: The low-level networking components, including the `NioEngine`.
-   `com.pranavkapoorr.loadbalancer.registry`: The `ServiceRegistry` for managing the list of backends.
-   `com.pranavkapoorr.loadbalancer.strategy`: Load balancing algorithms, such as `RoundRobinStrategy`.

## How to Run the Application

### Prerequisites

-   Java 17 or higher
-   Apache Maven

### Running

1.  **Configure Your Services**: Edit the `src/main/resources/config.yml` file to define the load balancer's port and the list of backend services you want to balance traffic across.

2.  **Start Your Backend Services**: Ensure that the backend services listed in your `config.yml` are running independently before you start the load balancer.

3.  **Run the `Main` Class**: You can run the application directly from your IDE by running the `main` method in `com.pranavkapoorr.Main`.

    Alternatively, you can build and run the application using Maven:
    ```sh
    # Compile the project
    mvn compile

    # Execute the main class
    mvn exec:java -Dexec.mainClass="com.pranavkapoorr.Main"
    ```

The load balancer will start and begin accepting traffic on the port specified in the configuration file.

## How to Run the Tests

The project includes a comprehensive suite of unit and integration tests to ensure its correctness and reliability.

### Running All Tests

To run all unit and integration tests, execute the following Maven command from the project root:

```sh
mvn test
```

Maven will automatically find and run all tests in the `src/test/java` directory.

### Integration Test Coverage

The `LoadBalancerIntegrationTest.java` class specifically verifies the core functional requirements in a realistic, end-to-end environment. It automatically starts and stops mock backend services on random ports to ensure the tests are reliable and conflict-free.

The integration tests cover:

1.  **Balancing Traffic Across Multiple Services**: The `shouldBalanceTrafficAcrossMultipleServices` test sends multiple requests to the load balancer and asserts that the traffic was distributed evenly across all healthy backend services, confirming the Round Robin strategy is working.

2.  **Accepting Traffic from Many Clients**: The `shouldHandleConcurrentClients` test uses a thread pool to simulate 50 clients sending requests simultaneously. It verifies that the load balancer can handle the concurrent load without errors and that every client receives a response.

3.  **Removing a Service from Operation**: The `shouldRemoveAndReAddService_WhenHealthStatusChanges` test is a multi-phase scenario:
    -   It first verifies that traffic is balanced across two healthy services.
    -   It then simulates a service failure by shutting down one of the mock backends. It asserts that the load balancer detects the failure and routes all subsequent traffic **only** to the remaining healthy service.
    -   Finally, it simulates a service recovery by restarting the failed backend. It asserts that the load balancer detects the recovery and once again balances traffic across both services.
