package com.pranavkapoorr.loadbalancer.net;

import com.pranavkapoorr.loadbalancer.utils.LBLogger;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.StandardSocketOptions;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.util.Iterator;

/**
 * The core non-blocking I/O engine that powers the load balancer which uses
 * a single thread to manage all network connections and data forwarding.
 */
public class NioEngine implements AutoCloseable {
    // The multiplexer that monitors all registered channels for I/O events.
    private final Selector selector;
    // A flag to control the main event loop.
    private volatile boolean running = false;
    // The dedicated thread that runs the event loop.
    private Thread loopThread;


    public NioEngine() throws IOException {
        // Open the selector, which will manage all channels.
        this.selector = Selector.open();
    }

    /**
     * Binds the engine to a specific port and starts the event loop in a background thread
     * using port The port to listen on for incoming connections and factory used
     * to create connections to backend services.
     */
    public void bind(int port, ConnectionFactory factory) throws IOException {
        // Open a non-blocking server socket channel.
        ServerSocketChannel server = ServerSocketChannel.open();
        server.configureBlocking(false);
        // Set the SO_REUSEADDR option to allow reusing the port quickly.
        server.setOption(StandardSocketOptions.SO_REUSEADDR, true);
        // Bind the server socket to the specified port.
        server.bind(new InetSocketAddress(port));
        // Register the server channel with the selector to listen for new connection attempts (OP_ACCEPT).
        server.register(selector, SelectionKey.OP_ACCEPT, server);
        LBLogger.info("NIO engine started and listening on port " + port);

        // Start the main event loop in a new thread.
        running = true;
        loopThread = new Thread(() -> loop(factory), "nio-engine-loop");
        loopThread.start();
    }

    /**
     * The main event loop that processes all I/O events using factory for creating backend connections.
     */
    private void loop(ConnectionFactory factory) {
        // Allocate a reusable buffer for transferring data.
        ByteBuffer buffer = ByteBuffer.allocateDirect(16 * 1024);
        try {
            while (running) {
                // Block until at least one I/O event occurs.
                selector.select();
                // If the engine has been stopped, exit the loop.
                if (!running) break;

                // Process all selected keys.
                Iterator<SelectionKey> iter = selector.selectedKeys().iterator();
                while (iter.hasNext()) {
                    SelectionKey key = iter.next();
                    iter.remove(); // Remove the key to avoid processing it again.

                    if (!key.isValid()) continue; // Skip keys that have been cancelled.

                    if (key.isAcceptable()) {
                        // A new client is trying to connect.
                        handleAccept(key, factory);
                    } else if (key.isReadable()) {
                        // Data is available to be read from a channel.
                        handleRead(key, buffer);
                    }
                }
            }
        } catch (ClosedSelectorException e) {
            // This is expected during shutdown, so we can ignore it.
            LBLogger.info("NIO engine selector closed.");
        } catch (IOException e) {
            // Log any unexpected I/O errors.
            LBLogger.error("An error occurred in the NIO event loop", e);
        } finally {
            // Ensure the selector is closed when the loop exits.
            try { selector.close(); } catch (IOException ignored) {}
        }
    }

    /**
     * this function handles a new incoming client connection.
     */
    private void handleAccept(SelectionKey key, ConnectionFactory factory) throws IOException {
        ServerSocketChannel ssc = (ServerSocketChannel) key.channel();
        // Accept the new connection.
        SocketChannel client = ssc.accept();

        // cannot be null but still validating
        if (client == null) {
            return;
        }
        // Set the client socket to non-blocking.
        client.configureBlocking(false);
        LBLogger.info("Accepted new client connection from " + client.getRemoteAddress());

        // Use the factory to establish a connection to a backend service.
        SocketChannel backend = factory.connectToBackend(client);
        if (backend == null) {
            // If no backend is available, close the client connection.
            LBLogger.warn("No backend available for client " + client.getRemoteAddress() + ". Closing connection.");
            client.close();
            return;
        }
        // Set the backend socket to non-blocking.
        backend.configureBlocking(false);

        // Register both channels to listen for read events, and attach the other channel as a "peer".
        client.register(selector, SelectionKey.OP_READ, new Peer(backend));
        backend.register(selector, SelectionKey.OP_READ, new Peer(client));
    }

    /**
     * this function handles reading data from a channel and forwarding it to its peer.
     */
    private void handleRead(SelectionKey key, ByteBuffer buffer) throws IOException {
        SocketChannel from = (SocketChannel) key.channel();
        Peer peer = (Peer) key.attachment();
        SocketChannel to = peer.other;

        // Prepare the buffer for reading.
        buffer.clear();
        // Read data from the source channel.
        int read = from.read(buffer);
        if (read == -1) {
            // The client or backend has closed the connection.
            closePair(from, to);
            return;
        }
        buffer.flip(); // Prepare the buffer for writing.
        while (buffer.hasRemaining()) {
            // Write the data to the destination channel.
            to.write(buffer);
        }
    }

    /**
     * Closes a pair of connected client and backend sockets.
     */
    private void closePair(SocketChannel client, SocketChannel backend) {
        try {
            client.close();
        } catch (IOException ignored) {} //dont do anything
        try {
            backend.close();
        } catch (IOException ignored) {}//dont do anything
    }

    /**
     * Stops the event loop and closes the selector.
     */
    @Override
    public void close() {
        // Set the flag to stop the loop.
        running = false;
        // Unblock the selector.select() call.
        selector.wakeup();
        try {
            // Wait for the loop thread to finish.
            if (loopThread != null) {
                loopThread.join();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * A simple attachment to link a channel to its peer.
     */
    private static class Peer {
        final SocketChannel other;
        Peer(SocketChannel other) {
            this.other = other;
        }
    }

    /**
     * A factory for creating connections to backend services.
     */
    @FunctionalInterface
    public interface ConnectionFactory {
        SocketChannel connectToBackend(SocketChannel client) throws IOException;
    }
}