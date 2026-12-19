package network;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.*;

public class RoomDiscovery {

    private static final int UDP_PORT = 5001;

    private static final String REQUEST = "SCHWARZER_PETER_DISCOVER";

    private static final String RESPONSE = "SCHWARZER_PETER_ROOM";

    // Host: respond to discovery requests
    public static DatagramSocket startResponder(
            String roomName, int tcpPort, Lobby lobby)
            throws IOException {

        DatagramSocket socket = new DatagramSocket(UDP_PORT);

        String roomId = UUID.randomUUID().toString();

        Thread responder = new Thread(() -> {

            try (socket) {

                while (!socket.isClosed()) {

                    byte[] buffer = new byte[1024];

                    DatagramPacket packet = new DatagramPacket(
                            buffer, buffer.length);

                    socket.receive(packet);

                    String message = new String(
                            packet.getData(),
                            packet.getOffset(),
                            packet.getLength(),
                            StandardCharsets.UTF_8);

                    if (message.equals(REQUEST)) {

                        String availability = lobby.getRoomAvailability();

                        if (availability == null) {
                            continue;
                        }

                        String response = RESPONSE + "|"
                                + roomId + "|"
                                + roomName + "|"
                                + tcpPort + "|"
                                + availability;

                        byte[] data = response.getBytes(
                                StandardCharsets.UTF_8);

                        DatagramPacket reply = new DatagramPacket(
                                data,
                                data.length,
                                packet.getAddress(),
                                packet.getPort());

                        socket.send(reply);
                    }
                }

            } catch (IOException e) {

                System.out.println(
                        "Discovery stopped: " + e.getMessage());
            }
        });

        responder.setDaemon(true);
        responder.start();

        System.out.println("UDP discovery started on port "
                + UDP_PORT);

        return socket;
    }

    // Client: discover available rooms
    public static List<RoomInfo> scanRooms()
            throws IOException {

        Map<String, RoomInfo> rooms = new LinkedHashMap<>();

        try (DatagramSocket socket = new DatagramSocket()) {

            socket.setBroadcast(true);

            byte[] data = REQUEST.getBytes(
                    StandardCharsets.UTF_8);

            Set<InetAddress> destinations = new LinkedHashSet<>();

            // Allows testing on one computer
            destinations.add(
                    InetAddress.getByName("127.0.0.1"));

            // Find LAN broadcast addresses
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();

            while (interfaces.hasMoreElements()) {

                NetworkInterface network = interfaces.nextElement();

                if (!network.isUp() || network.isLoopback()) {
                    continue;
                }

                for (InterfaceAddress address : network.getInterfaceAddresses()) {

                    if (address.getBroadcast() != null) {

                        destinations.add(address.getBroadcast());
                    }
                }
            }

            // Send discovery requests
            for (InetAddress destination : destinations) {

                DatagramPacket request = new DatagramPacket(
                        data,
                        data.length,
                        destination,
                        UDP_PORT);

                try {

                    socket.send(request);

                } catch (IOException e) {

                    System.out.println(
                            "Could not scan " + destination);
                }
            }

            // Wait up to two seconds for replies
            long deadline = System.currentTimeMillis() + 2000;

            while (System.currentTimeMillis() < deadline) {

                int remaining = (int) Math.max(
                        1,
                        deadline - System.currentTimeMillis());

                socket.setSoTimeout(remaining);

                byte[] buffer = new byte[1024];

                DatagramPacket reply = new DatagramPacket(
                        buffer, buffer.length);

                try {

                    socket.receive(reply);

                } catch (SocketTimeoutException e) {
                    break;
                }

                String message = new String(
                        reply.getData(),
                        reply.getOffset(),
                        reply.getLength(),
                        StandardCharsets.UTF_8);

                String[] parts = message.split("\\|", -1);

                if (parts.length != 6 ||
                        !parts[0].equals(RESPONSE)) {
                    continue;
                }

                try {

                    int port = Integer.parseInt(parts[3]);
                    int count = Integer.parseInt(parts[4]);
                    int max = Integer.parseInt(parts[5]);

                    if (port < 1 || port > 65535 ||
                            count < 0 || count >= max ||
                            max > 4) {
                        continue;
                    }

                    RoomInfo room = new RoomInfo(
                            parts[2],
                            reply.getAddress().getHostAddress(),
                            port,
                            count,
                            max);

                    // Avoid displaying the same room twice
                    rooms.putIfAbsent(parts[1], room);

                } catch (NumberFormatException e) {

                    // Ignore invalid responses
                }
            }
        }

        return new ArrayList<>(rooms.values());
    }

    // Test room discovery
    public static void main(String[] args)
            throws IOException {

        System.out.println("Searching for LAN rooms...");

        List<RoomInfo> rooms = scanRooms();

        if (rooms.isEmpty()) {
            System.out.println("No available rooms found");
        }

        for (RoomInfo room : rooms) {
            System.out.println(room);
        }
    }
}