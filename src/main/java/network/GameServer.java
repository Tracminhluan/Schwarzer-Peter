package network;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class GameServer implements AutoCloseable {

    public static final int PORT = 5000;

    private final Lobby lobby = new Lobby();

    private final ServerSocket serverSocket;

    private DatagramSocket discoverySocket;

    private final Set<Socket> clients = ConcurrentHashMap.newKeySet();

    private volatile boolean closed = false;

    // Constructor starts the TCP server
    public GameServer() throws IOException {

        serverSocket = new ServerSocket(PORT);

        Thread serverThread = new Thread(this::acceptClients);

        serverThread.setDaemon(true);
        serverThread.start();
    }

    private void acceptClients() {

        while (!closed) {

            try {

                Socket socket = serverSocket.accept();

                clients.add(socket);

                if (closed) {
                    clients.remove(socket);
                    socket.close();
                    break;
                }

                Thread thread = new Thread(
                        () -> handleClient(socket));

                thread.setDaemon(true);
                thread.start();

            } catch (IOException e) {

                if (!closed) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }

    public void startDiscovery(String roomName)
            throws IOException {

        discoverySocket = RoomDiscovery.startResponder(
                roomName, PORT, lobby);
    }

    private void handleClient(Socket socket) {

        String name = null;
        boolean joined = false;

        try (
                Socket client = socket;

                BufferedReader input = new BufferedReader(
                        new InputStreamReader(
                                client.getInputStream(),
                                StandardCharsets.UTF_8));

                PrintWriter output = new PrintWriter(
                        client.getOutputStream(),
                        true,
                        StandardCharsets.UTF_8)) {

            String message = input.readLine();

            if (message == null ||
                    !message.startsWith("JOIN ")) {

                output.println("ERROR: Invalid request");
                return;
            }

            name = message.substring(5).trim();

            joined = lobby.join(name, output);

            if (!joined) {
                return;
            }

            while ((message = input.readLine()) != null) {

                if (message.equals("START")) {

                    lobby.startGame(name);

                } else if (message.equals("RESTART")) {

                    lobby.restartGame(name);

                } else if (message.startsWith("DRAW ")) {

                    lobby.drawCard(name, message);

                } else if (message.equals("QUIT")) {

                    break;

                } else {

                    output.println("ERROR: Unknown command.");
                }
            }

        } catch (IOException e) {

            if (!closed) {
                System.out.println(e.getMessage());
            }

        } finally {

            clients.remove(socket);

            if (joined) {
                lobby.leave(name);
            }
        }
    }

    @Override
    public void close() {

        closed = true;

        if (discoverySocket != null) {
            discoverySocket.close();
        }

        try {
            serverSocket.close();
        } catch (IOException ignored) {
        }

        for (Socket client : clients) {
            try {
                client.close();
            } catch (IOException ignored) {
            }
        }
    }
}