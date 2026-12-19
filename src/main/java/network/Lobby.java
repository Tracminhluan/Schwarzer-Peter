package network;

import game.GameEngine;
import model.Card;
import model.Player;

import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Lobby {

    private static final int MAX_PLAYERS = 4;
    private static final int MIN_PLAYERS = 2;

    private final Map<String, PrintWriter> players = new LinkedHashMap<>();

    private String host;

    private boolean gameStarted = false;

    private GameEngine game;

    private int turnNumber = 1;

    public synchronized boolean join(
            String name, PrintWriter output) {

        if (gameStarted) {
            output.println("ERROR: Game already started.");
            return false;
        }

        if (players.size() >= MAX_PLAYERS) {
            output.println("ERROR: Room is full.");
            return false;
        }

        if (name.isBlank() || players.containsKey(name)) {
            output.println("ERROR: Invalid or duplicate name.");
            return false;
        }

        if (players.isEmpty()) {
            host = name;
        }

        players.put(name, output);

        output.println("WELCOME: " + name);

        broadcastLobby();

        return true;
    }

    public synchronized void leave(String name) {

        if (players.remove(name) == null) {
            return;
        }

        if (players.isEmpty()) {

            host = null;
            gameStarted = false;
            game = null;

            return;
        }

        if (name.equals(host)) {
            host = players.keySet().iterator().next();
        }

        if (gameStarted) {

            if (game != null && !game.isGameOver()) {

                game = null;

                broadcast("GAME_ABORTED");
            }

        } else {

            broadcastLobby();
        }
    }

    public synchronized void startGame(String name) {

        PrintWriter output = players.get(name);

        if (output == null) {
            return;
        }

        if (!name.equals(host)) {

            output.println(
                    "ERROR: Only the host can start the game.");

            return;
        }

        if (gameStarted) {

            output.println("ERROR: Game already started.");

            return;
        }

        if (players.size() < MIN_PLAYERS) {

            output.println(
                    "ERROR: At least two players are required.");

            return;
        }

        // Create the actual game
        game = new GameEngine(
                new ArrayList<>(players.keySet()));

        game.startGame();

        gameStarted = true;
        turnNumber = 1;

        broadcast("GAME_STARTED");

        sendGameState("Game started!");
    }

    public synchronized void drawCard(
            String name, String message) {

        PrintWriter output = players.get(name);

        if (output == null) {
            return;
        }

        if (game == null || game.isGameOver()) {

            output.println("ERROR: No active game.");

            return;
        }

        if (!game.getCurrentPlayer().getName().equals(name)) {

            output.println("ERROR: It is not your turn.");

            return;
        }

        String[] parts = message.split("\\s+");

        if (parts.length != 3) {

            output.println("ERROR: Invalid draw command.");

            return;
        }

        try {

            int receivedTurn = Integer.parseInt(parts[1]);
            int cardIndex = Integer.parseInt(parts[2]);

            if (receivedTurn != turnNumber) {

                output.println("ERROR: Turn has changed.");

                return;
            }

            if (cardIndex < 0 ||
                    cardIndex >= game.getTargetPlayer().getCardCount()) {

                output.println("ERROR: Invalid card index.");

                return;
            }

            boolean matched = game.playTurn(cardIndex);

            turnNumber++;

            String result = matched
                    ? name + " found a matching pair!"
                    : name + " drew a card.";

            sendGameState(result);

        } catch (NumberFormatException e) {

            output.println("ERROR: Invalid draw command.");
        }
    }

    private void sendGameState(String status) {

        if (game.isGameOver()) {

            broadcast("GAME_OVER|"
                    + encode(game.getLoser().getName()));

            return;
        }

        Player current = game.getCurrentPlayer();
        Player target = game.getTargetPlayer();

        StringBuilder playerCounts = new StringBuilder();

        for (Player player : game.getPlayers()) {

            playerCounts.append(player.getName())
                    .append(": ")
                    .append(player.getCardCount())
                    .append(" cards\n");
        }

        // Send a personalized game state to each player
        for (Player player : game.getPlayers()) {

            PrintWriter output = players.get(player.getName());

            if (output == null) {
                continue;
            }

            List<String> imagePaths = new ArrayList<>();

            for (Card card : player.getHand()) {
                imagePaths.add(card.getImagePath());
            }

            String hand = String.join("\n", imagePaths);

            boolean canDraw = player.getName()
                    .equals(current.getName());

            String message = "STATE|"
                    + turnNumber + "|"
                    + canDraw + "|"
                    + encode(current.getName()) + "|"
                    + encode(target.getName()) + "|"
                    + target.getCardCount() + "|"
                    + encode(playerCounts.toString()) + "|"
                    + encode(hand) + "|"
                    + encode(status);

            output.println(message);
        }
    }

    private static String encode(String text) {

        return Base64.getEncoder().encodeToString(
                text.getBytes(StandardCharsets.UTF_8));
    }

    private void broadcastLobby() {

        broadcast("LOBBY: " + players.keySet()
                + " | Host: " + host
                + " | Players: "
                + players.size() + "/" + MAX_PLAYERS);
    }

    private void broadcast(String message) {

        for (PrintWriter output : players.values()) {
            output.println(message);
        }
    }

    public synchronized String getRoomAvailability() {

        if (gameStarted || players.size() >= MAX_PLAYERS) {
            return null;
        }

        return players.size() + "|" + MAX_PLAYERS;
    }

    public synchronized void restartGame(String name) {

        PrintWriter output = players.get(name);

        if (output == null) {
            return;
        }

        // Only the host can restart the game
        if (!name.equals(host)) {

            output.println(
                    "ERROR: Only the host can restart the game.");

            return;
        }

        // Check whether the previous game has finished
        if (!gameStarted || game == null || !game.isGameOver()) {

            output.println(
                    "ERROR: The previous game has not finished.");

            return;
        }

        // Minimum number of players
        if (players.size() < MIN_PLAYERS) {

            output.println(
                    "ERROR: At least two players are required.");

            return;
        }

        // Create a fresh game engine
        game = new GameEngine(
                new ArrayList<>(players.keySet()));

        game.startGame();

        // Keep turn numbers unique between rounds
        turnNumber++;

        // Send the new game state to all players
        sendGameState("New round started!");
    }
}