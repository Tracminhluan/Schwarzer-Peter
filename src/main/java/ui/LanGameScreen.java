package ui;

import network.GameClient;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class LanGameScreen {

    private final Scene scene;
    private final GameClient client;
    private final Runnable leaveRoom;
    private final boolean hosting;

    private Label statusLabel;
    private FlowPane opponentCards;
    private boolean canDraw;
    private Button pendingCard;
    private Button replayButton;

    public LanGameScreen(
            Scene scene,
            GameClient client,
            boolean hosting,
            Runnable leaveRoom) {

        this.scene = scene;
        this.client = client;
        this.hosting = hosting;
        this.leaveRoom = leaveRoom;
    }

    // PROCESS INCOMING SERVER MESSAGES
    public boolean handleMessage(String message) {

        if (message.startsWith("STATE|")) {

            showGame(message);

            return true;
        }

        if (message.startsWith("GAME_OVER|")) {

            String loser = decode(
                    message.substring("GAME_OVER|".length()));

            showEndScreen(
                    "Game Over!",
                    loser + " holds Schwarzer Peter and loses!",
                    true);

            return true;
        }

        if (message.equals("GAME_ABORTED")) {

            showEndScreen(
                    "Game ended",
                    "A player has left the room.",
                    false);

            return true;
        }

        if (message.startsWith("ERROR:") &&
                statusLabel != null) {

            statusLabel.setText(message);

            if (pendingCard != null) {

                CardAnimation.reset(pendingCard);

                pendingCard = null;
            }

            if (opponentCards != null && canDraw) {

                opponentCards.setDisable(false);
            }

            // Enable replay again if the request was rejected
            if (replayButton != null) {

                replayButton.setDisable(false);
            }

            return true;
        }

        return false;
    }

    // LAN GAMEPLAY SCREEN
    private void showGame(String message) {

        String[] parts = message.split("\\|", -1);

        if (parts.length != 9) {

            return;
        }

        pendingCard = null;
        replayButton = null;

        // Decode game state
        int turnNumber = Integer.parseInt(parts[1]);

        canDraw = Boolean.parseBoolean(parts[2]);

        String currentPlayer = decode(parts[3]);
        String targetPlayer = decode(parts[4]);

        int targetCount = Integer.parseInt(parts[5]);

        String playerCounts = decode(parts[6]);
        String hand = decode(parts[7]);
        String status = decode(parts[8]);

        // Create the gameplay layout
        VBox root = new VBox(20);

        root.setPadding(new Insets(20));

        Label title = new Label("Schwarzer Peter - LAN");

        title.getStyleClass().add("screen-title");

        // Display player card counts
        Label players = new Label(playerCounts);

        // Display the current player's turn
        Label turn = new Label(
                canDraw
                        ? "Your turn!"
                        : currentPlayer + "'s turn");

        turn.getStyleClass().add("turn-label");

        // Display game status
        statusLabel = new Label(status);

        statusLabel.getStyleClass().add("status-label");

        statusLabel.setWrapText(true);

        // Opponent information
        Label opponentLabel = new Label(
                canDraw
                        ? "Draw from " + targetPlayer
                        : "Waiting for " + currentPlayer);

        opponentCards = new FlowPane(10, 10);

        // Display concealed opponent cards
        for (int i = 0; i < targetCount; i++) {

            final int cardIndex = i;

            Button cardButton = new Button();

            cardButton.setPrefSize(85, 128);

            cardButton.setAccessibleText(
                    "Draw card " + (i + 1));

            cardButton.getStyleClass().add("card-back");

            cardButton.setOnAction(e -> {

                // Prevent multiple draw requests
                opponentCards.setDisable(true);

                // Remember the selected card
                pendingCard = cardButton;

                // Animate before sending the draw command
                CardAnimation.playDraw(cardButton, () -> {

                    client.send(
                            "DRAW " + turnNumber
                                    + " " + cardIndex);
                });
            });

            opponentCards.getChildren().add(cardButton);
        }

        // Only the current player can draw
        opponentCards.setDisable(!canDraw);

        // Display the player's own hand
        Label handLabel = new Label("Your hand:");

        FlowPane ownCards = new FlowPane(10, 10);

        if (!hand.isEmpty()) {

            for (String imagePath : hand.split("\n")) {

                URL imageUrl = getClass().getResource(
                        "/" + imagePath);

                if (imageUrl != null) {

                    Image image = new Image(
                            imageUrl.toExternalForm());

                    ImageView cardView = new ImageView(image);

                    cardView.setFitWidth(85);
                    cardView.setPreserveRatio(true);

                    cardView.getStyleClass().add("card-face");

                    ownCards.getChildren().add(cardView);

                } else {

                    ownCards.getChildren().add(
                            new Label(
                                    "Missing: " + imagePath));
                }
            }

        } else {

            Label emptyHand = new Label(
                    "You have no cards left!");

            emptyHand.getStyleClass().add("status-label");

            ownCards.getChildren().add(emptyHand);
        }

        // Leave room button
        Button leaveButton = new Button("Leave Room");

        leaveButton.setPrefWidth(150);

        leaveButton.setOnAction(e -> leaveRoom.run());

        // Assemble gameplay screen
        root.getChildren().addAll(
                title,
                players,
                turn,
                statusLabel,
                opponentLabel,
                opponentCards,
                handLabel,
                ownCards,
                leaveButton);

        ScrollPane scrollPane = new ScrollPane(root);

        scrollPane.setFitToWidth(true);

        scene.setRoot(scrollPane);
    }

    // GAME OVER OR GAME ABORTED SCREEN
    private void showEndScreen(
            String titleText,
            String resultText,
            boolean replayAllowed) {

        opponentCards = null;
        pendingCard = null;
        replayButton = null;
        canDraw = false;

        VBox root = new VBox(20);

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        Label title = new Label(titleText);

        title.getStyleClass().add("screen-title");

        Label result = new Label(resultText);

        result.getStyleClass().add("status-label");

        statusLabel = new Label();

        statusLabel.getStyleClass().add("status-label");
        statusLabel.setWrapText(true);

        root.getChildren().addAll(title, result);

        // Replay is available only after a normal game
        if (replayAllowed) {

            if (hosting) {

                replayButton = new Button("New Game");

                replayButton.setPrefWidth(200);

                replayButton.setOnAction(e -> {

                    replayButton.setDisable(true);

                    statusLabel.setText(
                            "Starting a new round...");

                    client.send("RESTART");
                });

                root.getChildren().add(replayButton);

            } else {

                statusLabel.setText(
                        "Waiting for the host to start a new round...");
            }
        }

        Button leaveButton = new Button("Main Menu");

        leaveButton.setPrefWidth(200);

        leaveButton.setOnAction(e -> leaveRoom.run());

        root.getChildren().addAll(
                statusLabel,
                leaveButton);

        scene.setRoot(root);
    }

    // DECODE BASE64 MESSAGES
    private static String decode(String text) {

        return new String(
                Base64.getDecoder().decode(text),
                StandardCharsets.UTF_8);
    }
}