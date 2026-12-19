package ui;

import game.GameEngine;
import model.Card;
import model.Player;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.layout.FlowPane;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class GameApp extends Application {

    private GameEngine game;
    private Scene scene;
    private LanMenu lanMenu;

    private List<String> localPlayerNames = List.of("Peter", "Anna", "Max");

    @Override
    public void start(Stage stage) {

        scene = new Scene(new VBox(), 900, 650);

        // Load CSS stylesheet
        URL cssUrl = getClass().getResource("/css/style.css");

        if (cssUrl != null) {

            scene.getStylesheets().add(
                    cssUrl.toExternalForm());

        } else {

            System.out.println("Warning: style.css not found.");
        }

        // Initialize LAN menu
        lanMenu = new LanMenu(scene, this::showMainMenu);

        stage.setTitle("Schwarzer Peter");
        stage.setScene(scene);

        showMainMenu();

        stage.show();
    }

    // MAIN MENU
    private void showMainMenu() {

        VBox root = new VBox(20);

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        Label title = new Label("Schwarzer Peter");

        title.getStyleClass().addAll(
                "screen-title", "main-title");

        Button localButton = new Button("Local Game");
        Button createButton = new Button("Create LAN Room");
        Button joinButton = new Button("Find LAN Rooms");
        Button exitButton = new Button("Exit");

        localButton.setPrefWidth(200);
        createButton.setPrefWidth(200);
        joinButton.setPrefWidth(200);
        exitButton.setPrefWidth(200);

        localButton.setOnAction(e -> showLocalSetup());

        createButton.setOnAction(
                e -> lanMenu.showCreateRoom());

        joinButton.setOnAction(
                e -> lanMenu.showRoomList());

        exitButton.setOnAction(e -> Platform.exit());

        root.getChildren().addAll(
                title,
                localButton,
                createButton,
                joinButton,
                exitButton);

        scene.setRoot(root);
    }

    // LOCAL GAME SETUP
    private void showLocalSetup() {

        VBox root = new VBox(20);

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        Label title = new Label("Local Game Setup");

        title.getStyleClass().add("screen-title");

        Label countLabel = new Label("Number of players:");

        ComboBox<Integer> playerCount = new ComboBox<>();

        playerCount.getItems().addAll(2, 3, 4);

        playerCount.setValue(localPlayerNames.size());

        VBox nameBox = new VBox(10);

        nameBox.setAlignment(Pos.CENTER);

        List<TextField> nameFields = new ArrayList<>();

        // Create four possible name fields
        for (int i = 0; i < 4; i++) {

            TextField field = new TextField();

            field.setPromptText("Player " + (i + 1));
            field.setMaxWidth(250);

            if (i < localPlayerNames.size()) {

                field.setText(localPlayerNames.get(i));

            } else {

                field.setText("Player " + (i + 1));
            }

            nameFields.add(field);
        }

        // Display the initial number of fields
        nameBox.getChildren().setAll(
                nameFields.subList(
                        0, playerCount.getValue()));

        // Update fields when player count changes
        playerCount.setOnAction(e -> {

            nameBox.getChildren().setAll(
                    nameFields.subList(
                            0, playerCount.getValue()));
        });

        Label status = new Label();

        status.getStyleClass().add("status-label");

        Button startButton = new Button("Start Game");
        Button backButton = new Button("Back");

        startButton.setPrefWidth(200);
        backButton.setPrefWidth(200);

        startButton.setOnAction(e -> {

            List<String> names = new ArrayList<>();

            for (int i = 0; i < playerCount.getValue(); i++) {

                String name = nameFields.get(i)
                        .getText()
                        .trim();

                // Check empty names
                if (name.isEmpty()) {

                    status.setText(
                            "Please enter all player names.");

                    return;
                }

                // Check duplicate names
                if (names.stream().anyMatch(
                        existing -> existing.equalsIgnoreCase(name))) {

                    status.setText(
                            "Player names must be unique.");

                    return;
                }

                names.add(name);
            }

            localPlayerNames = List.copyOf(names);

            newGame();
        });

        backButton.setOnAction(e -> showMainMenu());

        root.getChildren().addAll(
                title,
                countLabel,
                playerCount,
                nameBox,
                status,
                startButton,
                backButton);

        scene.setRoot(root);
    }

    // START A NEW LOCAL GAME
    private void newGame() {

        game = new GameEngine(localPlayerNames);

        game.startGame();

        showReadyScreen("Game started!");
    }

    // PLAYER HANDOVER SCREEN
    private void showReadyScreen(String message) {

        if (game.isGameOver()) {

            showGameOver();

            return;
        }

        VBox root = new VBox(20);

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        Label status = new Label(message);

        status.getStyleClass().add("status-label");

        Label turn = new Label(
                "Pass the computer to "
                        + game.getCurrentPlayer().getName());

        turn.getStyleClass().add("turn-label");

        Button readyButton = new Button("I am ready");

        readyButton.setPrefWidth(200);

        readyButton.setOnAction(e -> showGameScreen());

        root.getChildren().addAll(
                status,
                turn,
                readyButton);

        scene.setRoot(root);
    }

    // LOCAL GAMEPLAY SCREEN
    private void showGameScreen() {

        Player current = game.getCurrentPlayer();
        Player target = game.getTargetPlayer();

        VBox root = new VBox(20);

        root.setPadding(new Insets(20));

        Label title = new Label("Schwarzer Peter");

        title.getStyleClass().add("screen-title");

        root.getChildren().add(title);

        // Display every player's card count
        for (Player player : game.getPlayers()) {

            Label info = new Label(
                    player.getName() + ": "
                            + player.getCardCount() + " cards");

            root.getChildren().add(info);
        }

        // Display the current player's turn
        Label turn = new Label(
                current.getName() + "'s turn");

        turn.getStyleClass().add("turn-label");

        root.getChildren().add(turn);

        // Display the opponent's concealed cards
        Label opponent = new Label(
                "Draw from " + target.getName());

        FlowPane opponentCards = new FlowPane(10, 10);

        for (int i = 0; i < target.getCardCount(); i++) {

            final int cardIndex = i;

            Button cardButton = new Button();

            cardButton.setPrefSize(85, 128);

            cardButton.setAccessibleText(
                    "Draw card " + (i + 1));

            cardButton.getStyleClass().add("card-back");

            cardButton.setOnAction(e -> {

                // Prevent multiple clicks during the animation
                opponentCards.setDisable(true);

                CardAnimation.playDraw(cardButton, () -> {

                    boolean matched = game.playTurn(cardIndex);

                    String message = matched
                            ? "Matching pair found!"
                            : "No matching pair.";

                    showReadyScreen(message);
                });
            });

            opponentCards.getChildren().add(cardButton);
        }

        root.getChildren().addAll(
                opponent,
                opponentCards);

        // Display the current player's hand
        Label handLabel = new Label("Your hand:");

        FlowPane hand = new FlowPane(10, 10);

        for (Card card : current.getHand()) {

            URL imageUrl = getClass().getResource(
                    "/" + card.getImagePath());

            if (imageUrl != null) {

                Image image = new Image(
                        imageUrl.toExternalForm());

                ImageView cardView = new ImageView(image);

                cardView.setFitWidth(85);
                cardView.setPreserveRatio(true);

                cardView.getStyleClass().add("card-face");

                hand.getChildren().add(cardView);

            } else {

                hand.getChildren().add(
                        new Label(
                                "Missing: " + card.getImagePath()));
            }
        }

        root.getChildren().addAll(
                handLabel,
                hand);

        ScrollPane scrollPane = new ScrollPane(root);

        scrollPane.setFitToWidth(true);

        scene.setRoot(scrollPane);
    }

    // GAME OVER SCREEN
    private void showGameOver() {

        VBox root = new VBox(20);

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        Label title = new Label("Game Over!");

        title.getStyleClass().add("screen-title");

        Label result = new Label(
                game.getLoser().getName()
                        + " holds Schwarzer Peter and loses!");

        result.getStyleClass().add("status-label");

        Button restartButton = new Button("New Game");
        Button menuButton = new Button("Main Menu");

        restartButton.setPrefWidth(200);
        menuButton.setPrefWidth(200);

        restartButton.setOnAction(e -> newGame());

        menuButton.setOnAction(e -> showMainMenu());

        root.getChildren().addAll(
                title,
                result,
                restartButton,
                menuButton);

        scene.setRoot(root);
    }

    // CLOSE NETWORK CONNECTIONS
    @Override
    public void stop() {

        if (lanMenu != null) {

            lanMenu.close();
        }
    }

    // APPLICATION ENTRY POINT
    public static void main(String[] args) {

        launch(args);
    }
}