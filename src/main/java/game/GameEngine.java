package game;

import model.Card;
import model.Deck;
import model.Player;

import java.util.ArrayList;
import java.util.List;

public class GameEngine {

    private final Deck deck = new Deck();
    private final List<Player> players = new ArrayList<>();

    private int currentPlayerIndex = -1;
    private boolean started = false;

    // Constructor
    public GameEngine(List<String> playerNames) {

        if (playerNames.size() < 2 || playerNames.size() > 4) {
            throw new IllegalArgumentException(
                    "The game requires 2-4 players"
            );
        }

        for (int i = 0; i < playerNames.size(); i++) {
            players.add(new Player(i + 1, playerNames.get(i)));
        }
    }

    // Start the game
    public void startGame() {

        if (started) {
            throw new IllegalStateException("Game already started");
        }

        deck.shuffle();

        int index = 0;

        while (!deck.isEmpty()) {

            Card card = deck.draw();

            players.get(index).receiveCard(card);

            index = (index + 1) % players.size();
        }

        started = true;

        if (!isGameOver()) {
            currentPlayerIndex = findNextActivePlayer(-1);
        }
    }

    public List<Player> getPlayers() {
        return List.copyOf(players);
    }

    // Get the current player
    public Player getCurrentPlayer() {
        checkGameActive();
        return players.get(currentPlayerIndex);
    }

    // Get the player from whom a card will be drawn
    public Player getTargetPlayer() {
        checkGameActive();

        int targetIndex =
                findNextActivePlayer(currentPlayerIndex);

        return players.get(targetIndex);
    }

    // Find the next player who still has cards
    private int findNextActivePlayer(int fromIndex) {

        for (int i = 1; i <= players.size(); i++) {

            int index = (fromIndex + i) % players.size();

            if (players.get(index).hasCards()) {
                return index;
            }
        }

        return -1;
    }

    // Process a player's turn
    public boolean playTurn(int cardIndex) {

        checkGameActive();

        Player current = getCurrentPlayer();
        Player target = getTargetPlayer();

        if (cardIndex < 0 ||
                cardIndex >= target.getCardCount()) {

            throw new IllegalArgumentException(
                    "Invalid card index"
            );
        }

        Card drawnCard = target.removeCard(cardIndex);

        boolean matched = current.receiveCard(drawnCard);

        if (isGameOver()) {
            currentPlayerIndex = -1;
        } else {
            currentPlayerIndex =
                    findNextActivePlayer(currentPlayerIndex);
        }

        return matched;
    }

    // Check whether only one player still holds cards
    public boolean isGameOver() {

        if (!started) {
            return false;
        }

        int activePlayers = 0;

        for (Player player : players) {
            if (player.hasCards()) {
                activePlayers++;
            }
        }

        return activePlayers == 1;
    }

    // Find the losing player
    public Player getLoser() {

        if (!isGameOver()) {
            return null;
        }

        for (Player player : players) {
            if (player.hasCards()) {
                return player;
            }
        }

        return null;
    }

    private void checkGameActive() {

        if (!started || isGameOver()) {
            throw new IllegalStateException(
                    "The game is not active"
            );
        }
    }
}