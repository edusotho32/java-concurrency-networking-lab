package dev.edusotho.network;

import dev.edusotho.concurrency.ReservationResult;
import dev.edusotho.concurrency.SeatInventory;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** A bounded line protocol used to exercise real TCP sockets and concurrent clients. */
public final class LineProtocolServer implements Closeable {
    private final SeatInventory inventory;
    private final ServerSocket serverSocket;
    private final ExecutorService acceptor = Executors.newSingleThreadExecutor();
    private final ExecutorService clients = Executors.newFixedThreadPool(8);
    private volatile boolean running;

    public LineProtocolServer(SeatInventory inventory, int port) throws IOException {
        this.inventory = inventory;
        this.serverSocket = new ServerSocket(port);
        this.serverSocket.setReuseAddress(true);
    }

    public int port() {
        return serverSocket.getLocalPort();
    }

    public synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        acceptor.submit(new Runnable() {
            @Override
            public void run() {
                acceptLoop();
            }
        });
    }

    private void acceptLoop() {
        while (running) {
            try {
                final Socket socket = serverSocket.accept();
                clients.submit(new Runnable() {
                    @Override
                    public void run() {
                        handle(socket);
                    }
                });
            } catch (IOException error) {
                if (running) {
                    throw new IllegalStateException("accept loop failed", error);
                }
            }
        }
    }

    private void handle(Socket socket) {
        try (Socket client = socket;
             BufferedReader input = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter output = new PrintWriter(client.getOutputStream(), true)) {
            client.setSoTimeout(2000);
            output.println(execute(input.readLine()));
        } catch (IOException ignored) {
            // The client owns its network failure. The server keeps accepting new work.
        }
    }

    String execute(String line) {
        if (line == null) {
            return "ERROR empty-command";
        }
        String[] parts = line.trim().split("\\s+");
        if (parts.length == 1 && "PING".equalsIgnoreCase(parts[0])) {
            return "PONG";
        }
        if (parts.length == 1 && "AVAILABLE".equalsIgnoreCase(parts[0])) {
            return "AVAILABLE " + inventory.available();
        }
        if (parts.length == 3 && "RESERVE".equalsIgnoreCase(parts[0])) {
            try {
                ReservationResult result = inventory.reserve(parts[1], Integer.parseInt(parts[2]));
                return (result.isAccepted() ? "ACCEPTED " : "REJECTED ")
                    + result.getRemaining() + (result.isReplay() ? " REPLAY" : " NEW");
            } catch (IllegalArgumentException error) {
                return "ERROR invalid-reservation";
            }
        }
        return "ERROR unknown-command";
    }

    @Override
    public void close() throws IOException {
        running = false;
        serverSocket.close();
        acceptor.shutdownNow();
        clients.shutdownNow();
        await(acceptor);
        await(clients);
    }

    private static void await(ExecutorService executor) {
        try {
            executor.awaitTermination(2, TimeUnit.SECONDS);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }
}
