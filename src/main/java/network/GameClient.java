package network;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class GameClient implements AutoCloseable {

    private final Socket socket = new Socket();

    private final BufferedReader input;
    private final PrintWriter output;

    private volatile boolean closed = false;

    // Connect and join the room
    public GameClient(
            String host, int port, String name)
            throws IOException {

        try {

            socket.connect(
                    new InetSocketAddress(host, port),
                    3000
            );

            socket.setSoTimeout(3000);

            input = new BufferedReader(
                    new InputStreamReader(
                        socket.getInputStream(),
                        StandardCharsets.UTF_8
                    )
            );

            output = new PrintWriter(
                    socket.getOutputStream(),
                    true,
                    StandardCharsets.UTF_8
            );

            output.println("JOIN " + name);

            String response = input.readLine();

            if (response == null ||
                    !response.startsWith("WELCOME:")) {

                throw new IOException(
                    response == null
                        ? "Connection rejected"
                        : response
                );
            }

            socket.setSoTimeout(0);

        } catch (IOException e) {

            socket.close();
            throw e;
        }
    }

    // Receive messages in a separate thread
    public void startListening(
            Consumer<String> onMessage,
            Runnable onDisconnect) {

        Thread receiver = new Thread(() -> {

            try {

                String message;

                while ((message = input.readLine()) != null) {

                    onMessage.accept(message);
                }

            } catch (IOException e) {

                if (!closed) {
                    System.out.println(e.getMessage());
                }

            } finally {

                if (!closed) {
                    onDisconnect.run();
                }

                close();
            }
        });

        receiver.setDaemon(true);
        receiver.start();
    }

    // Send commands to the server
    public void send(String message) {

        if (!closed) {
            output.println(message);
        }
    }

    @Override
    public void close() {

        closed = true;

        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}