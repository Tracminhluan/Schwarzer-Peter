package model;

import java.util.ArrayList;
import java.util.List;

public class Player {

    private final int playerId;
    private final String name;
    private final List<Card> hand = new ArrayList<>();

    // Constructor
    public Player(int playerId, String name) {
        this.playerId = playerId;
        this.name = name;
    }

    public int getPlayerId() {
        return playerId;
    }

    public String getName() {
        return name;
    }

    public List<Card> getHand() {
        return List.copyOf(hand);
    }

    public int getCardCount() {
        return hand.size();
    }

    public boolean hasCards() {
        return !hand.isEmpty();
    }

    // Receive a card and check for a matching pair
    public boolean receiveCard(Card newCard) {

        for (int i = 0; i < hand.size(); i++) {

            if (hand.get(i).isMatch(newCard)) {
                hand.remove(i);
                return true;
            }
        }

        hand.add(newCard);
        return false;
    }

    // Remove and return a card from the hand
    public Card removeCard(int index) {
        return hand.remove(index);
    }
}