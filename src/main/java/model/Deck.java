package model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Deck {

    private final List<Card> cards = new ArrayList<>();

    public Deck() {

        int cardId = 1;

        for (int pairId = 1; pairId <= 16; pairId++) {

            cards.add(new Card(
                    cardId++,
                    pairId,
                    "images/" + pairId + ".jpg"
            ));

            cards.add(new Card(
                    cardId++,
                    pairId,
                    "images/" + pairId + " (2).jpg"
            ));
        }

        cards.add(new Card(
                cardId,
                -1,
                "images/schwarzer-peter.jpg"
        ));
    }

    public void shuffle() {
        Collections.shuffle(cards);
    }

    public Card draw() {
        if (cards.isEmpty()) {
            throw new IllegalStateException("Deck is empty");
        }

        return cards.remove(cards.size() - 1);
    }

    public int size() {
        return cards.size();
    }

    public boolean isEmpty() {
        return cards.isEmpty();
    }
}