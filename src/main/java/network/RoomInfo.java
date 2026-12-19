package network;

public record RoomInfo(
        String roomName,
        String hostAddress,
        int port,
        int playerCount,
        int maxPlayers
) {

    @Override
    public String toString() {

        return roomName + " | "
                + playerCount + "/" + maxPlayers
                + " players | "
                + hostAddress + ":" + port;
    }
}