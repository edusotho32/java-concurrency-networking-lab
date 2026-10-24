package dev.edusotho.network;

import dev.edusotho.concurrency.SeatInventory;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LineProtocolServerTest {
    @Test
    void servesTcpCommandsAndPreservesIdempotency() throws Exception {
        SeatInventory inventory = new SeatInventory(5);
        try (LineProtocolServer server = new LineProtocolServer(inventory, 0)) {
            server.start();
            assertEquals("PONG", send(server.port(), "PING"));
            assertEquals("ACCEPTED 3 NEW", send(server.port(), "RESERVE order-17 2"));
            assertEquals("ACCEPTED 3 REPLAY", send(server.port(), "RESERVE order-17 2"));
            assertEquals("AVAILABLE 3", send(server.port(), "AVAILABLE"));
            assertEquals("REJECTED 3 NEW", send(server.port(), "RESERVE order-18 4"));
        }
    }

    private static String send(int port, String command) throws Exception {
        try (Socket socket = new Socket("127.0.0.1", port);
             PrintWriter output = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            socket.setSoTimeout(2000);
            output.println(command);
            return input.readLine();
        }
    }
}
