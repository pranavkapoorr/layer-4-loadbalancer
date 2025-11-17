package com.pranavkapoorr.mock_bgservicehelpers;

import java.io.*;
import java.net.*;

public class MockBackgroundService implements AutoCloseable {
    private final int servicePort;
    private final ServerSocket serverSocket;
    private final Thread serviceThread;

    public MockBackgroundService(int servicePort) throws IOException {
        this.servicePort = servicePort;
        this.serverSocket = new ServerSocket();
        this.serverSocket.setOption(StandardSocketOptions.SO_REUSEADDR, true);
        this.serverSocket.bind(new java.net.InetSocketAddress(servicePort));
        this.serviceThread = new Thread(this::runService);
    }

    public void start() {
        serviceThread.start();
    }

    private void runService() {
        System.out.println("Mock service started on port " + servicePort);
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Socket clientSocket = serverSocket.accept();
                new Thread(() -> handleClient(clientSocket)).start();
            }
        } catch (IOException e) {
            if (!serverSocket.isClosed()) {
                System.err.println("Mock service error: " + e.getMessage());
            }
        }
    }

    private void handleClient(Socket clientSocket) {
        try (
                BufferedReader in = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                PrintWriter out = new PrintWriter(clientSocket.getOutputStream(), true)
        ) {
            String inputLine = in.readLine();
            if (inputLine != null) {
                // Echo back the port to identify the service
                out.println(servicePort);
            }
        } catch (IOException e) {
            // Ignore
        } finally {
            try {
                clientSocket.close();
            } catch (IOException e) {
                // Ignore
            }
        }
    }

    @Override
    public void close() throws IOException {
        serviceThread.interrupt();
        serverSocket.close();
    }

    public int getServicePort() {
        return servicePort;
    }
}