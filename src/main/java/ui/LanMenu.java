package ui;

import network.*;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.List;

public class LanMenu {

    private final Scene scene;
    private final Runnable backToMain;

    private GameServer server;
    private GameClient client;

    public LanMenu(Scene scene, Runnable backToMain) {

        this.scene = scene;
        this.backToMain = backToMain;
    }

    // COMMON LAYOUT
    private VBox createLayout() {

        VBox root = new VBox(15);

        root.setAlignment(Pos.CENTER);
        root.setPadding(new Insets(25));

        return root;
    }

    // CREATE ROOM SCREEN
    public void showCreateRoom() {

        VBox root = createLayout();

        Label title = new Label("Create LAN Room");

        title.getStyleClass().add("screen-title");

        TextField nameField = new TextField();

        nameField.setPromptText("Your name");
        nameField.setMaxWidth(250);

        TextField roomField = new TextField();

        roomField.setPromptText("Room name");
        roomField.setMaxWidth(250);

        Label status = new Label();

        status.getStyleClass().add("status-label");

        Button createButton = new Button("Create Room");
        Button backButton = new Button("Back");

        createButton.setPrefWidth(200);
        backButton.setPrefWidth(200);

        createButton.setOnAction(e -> {

            String name = nameField.getText().trim();
            String room = roomField.getText().trim();

            if (name.isEmpty() || room.isEmpty()
                    || room.contains("|")) {

                status.setText(
                        "Enter a valid name and room name");

                return;
            }

            connect(
                    "127.0.0.1",
                    GameServer.PORT,
                    name,
                    room,
                    true);
        });

        backButton.setOnAction(e -> backToMain.run());

        root.getChildren().addAll(
                title,
                nameField,
                roomField,
                createButton,
                status,
                backButton);

        scene.setRoot(root);
    }

    // FIND ROOMS SCREEN
    public void showRoomList() {

        VBox root = createLayout();

        Label title = new Label("Available LAN Rooms");

        title.getStyleClass().add("screen-title");

        TextField nameField = new TextField();

        nameField.setPromptText("Your name");
        nameField.setMaxWidth(250);

        ListView<RoomInfo> roomList = new ListView<>();

        roomList.setMaxWidth(550);
        roomList.setPrefHeight(220);

        Label status = new Label();

        status.getStyleClass().add("status-label");

        Button refreshButton = new Button("Refresh");

        Button joinButton = new Button("Join Selected Room");

        Button backButton = new Button("Back");

        refreshButton.setPrefWidth(220);
        joinButton.setPrefWidth(220);
        backButton.setPrefWidth(220);

        refreshButton.setOnAction(
                e -> scanRooms(
                        roomList, refreshButton, status));

        joinButton.setOnAction(e -> {

            RoomInfo room = roomList
                    .getSelectionModel()
                    .getSelectedItem();

            String name = nameField.getText().trim();

            if (room == null || name.isEmpty()) {

                status.setText(
                        "Enter your name and select a room");

                return;
            }

            connect(
                    room.hostAddress(),
                    room.port(),
                    name,
                    room.roomName(),
                    false);
        });

        backButton.setOnAction(e -> backToMain.run());

        root.getChildren().addAll(
                title,
                nameField,
                roomList,
                refreshButton,
                joinButton,
                status,
                backButton);

        scene.setRoot(root);

        scanRooms(roomList, refreshButton, status);
    }

    // SEARCH FOR ROOMS IN A BACKGROUND THREAD
    private void scanRooms(
            ListView<RoomInfo> roomList,
            Button refreshButton,
            Label status) {

        refreshButton.setDisable(true);

        roomList.getItems().clear();

        status.setText("Searching for rooms...");

        Thread thread = new Thread(() -> {

            try {

                List<RoomInfo> rooms = RoomDiscovery.scanRooms();

                Platform.runLater(() -> {

                    roomList.getItems().setAll(rooms);

                    if (rooms.isEmpty()) {

                        status.setText(
                                "No available rooms found.");

                    } else {

                        status.setText(
                                rooms.size() + " rooms found");
                    }

                    refreshButton.setDisable(false);
                });

            } catch (Exception e) {

                Platform.runLater(() -> {

                    status.setText("Search failed.");

                    refreshButton.setDisable(false);
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    // CONNECT TO ROOM
    private void connect(
            String address,
            int port,
            String name,
            String roomName,
            boolean hosting) {

        VBox loading = createLayout();

        Label loadingLabel = new Label("Connecting...");

        loadingLabel.getStyleClass().add("screen-title");

        loading.getChildren().add(loadingLabel);

        scene.setRoot(loading);

        Thread thread = new Thread(() -> {

            GameServer newServer = null;
            GameClient newClient = null;

            try {

                if (hosting) {

                    newServer = new GameServer();
                }

                newClient = new GameClient(
                        address, port, name);

                if (hosting) {

                    newServer.startDiscovery(roomName);
                }

                GameServer activeServer = newServer;
                GameClient activeClient = newClient;

                Platform.runLater(() -> {

                    server = activeServer;
                    client = activeClient;

                    showLobby(roomName, hosting);
                });

            } catch (Exception e) {

                if (newClient != null) {

                    newClient.close();
                }

                if (newServer != null) {

                    newServer.close();
                }

                Platform.runLater(() -> {

                    backToMain.run();

                    new Alert(
                            Alert.AlertType.ERROR,
                            "Connection failed: " + e.getMessage()).show();
                });
            }
        });

        thread.setDaemon(true);
        thread.start();
    }

    // LOBBY SCREEN
    private void showLobby(
            String roomName, boolean hosting) {

        VBox root = createLayout();

        Label title = new Label(roomName);

        title.getStyleClass().add("screen-title");

        Label players = new Label("Waiting for players...");

        players.setWrapText(true);
        players.setMaxWidth(550);

        Label status = new Label();

        status.getStyleClass().add("status-label");

        Button startButton = new Button("Start Game");

        startButton.setPrefWidth(200);
        startButton.setDisable(!hosting);

        startButton.setOnAction(
                e -> client.send("START"));

        Button leaveButton = new Button("Leave Room");

        leaveButton.setPrefWidth(200);

        leaveButton.setOnAction(e -> {

            close();
            backToMain.run();
        });

        GameClient activeClient = client;

        // Initialize LAN gameplay screen
        LanGameScreen lanGame = new LanGameScreen(
                scene,
                activeClient,
                hosting,
                () -> {
                    close();
                    backToMain.run();
                });

        // Listen to incoming server messages
        activeClient.startListening(

                message -> Platform.runLater(() -> {

                    if (client != activeClient) {
                        return;
                    }

                    if (lanGame.handleMessage(message)) {
                        return;
                    }

                    if (message.startsWith("LOBBY:")) {

                        players.setText(message);

                    } else if (message.equals("GAME_STARTED")) {

                        status.setText("Game started!");

                        startButton.setDisable(true);

                    } else {

                        status.setText(message);
                    }
                }),

                () -> Platform.runLater(() -> {

                    if (client != activeClient) {
                        return;
                    }

                    close();

                    backToMain.run();

                    new Alert(
                            Alert.AlertType.INFORMATION,
                            "Disconnected from room").show();
                }));

        root.getChildren().addAll(
                title,
                players,
                status,
                startButton,
                leaveButton);

        scene.setRoot(root);
    }

    // CLOSE ALL LAN CONNECTIONS
    public void close() {

        GameClient oldClient = client;

        client = null;

        if (oldClient != null) {

            oldClient.close();
        }

        if (server != null) {

            server.close();

            server = null;
        }
    }
}