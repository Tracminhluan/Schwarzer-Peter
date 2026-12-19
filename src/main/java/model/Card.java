package model;

public class Card {

    private final int cardId;
    private final int pairId;
    private final String imagePath;

    public Card(int cardId, int pairId, String imagePath) {
        this.cardId = cardId;
        this.pairId = pairId;
        this.imagePath = imagePath;
    }

    public int getCardId() {
        return cardId;
    }

    public int getPairId() {
        return pairId;
    }

    public String getImagePath() {
        return imagePath;
    }

    public boolean isBlackPeter() {
        return pairId == -1;
    }

    public boolean isMatch(Card other) {
        return other != null
                && this.cardId != other.cardId
                && !this.isBlackPeter()
                && !other.isBlackPeter()
                && this.pairId == other.pairId;
    }
}