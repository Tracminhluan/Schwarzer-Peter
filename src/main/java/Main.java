import game.GameEngine;
import model.Card;
import model.Player;

import java.util.List;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        GameEngine game = new GameEngine(
                List.of("Peter", "Anna", "Max")
        );

        game.startGame();

        System.out.println("===== SCHWARZER PETER =====");

        // Continue playing until the game ends
        while (!game.isGameOver()) {

            Player current = game.getCurrentPlayer();
            Player target = game.getTargetPlayer();

            System.out.println("\n-------------------------");

            // Display the number of cards of each player
            for (Player player : game.getPlayers()) {

                System.out.println(
                        player.getName() + ": "
                        + player.getCardCount() + " cards"
                );
            }

            System.out.println(
                    "\nCurrent turn: " + current.getName()
            );

            // Display the current player's hand
            System.out.println("Your hand:");

            for (Card card : current.getHand()) {
                System.out.println(card.getImagePath());
            }

            // Display information about the target player
            System.out.println(
                    "\nDraw a card from " + target.getName()
            );

            System.out.println(
                    "Select a card (1-"
                    + target.getCardCount() + "): "
            );

            int choice;

            // Validate player input
            while (true) {

                if (scanner.hasNextInt()) {

                    choice = scanner.nextInt();

                    if (choice >= 1 &&
                            choice <= target.getCardCount()) {
                        break;
                    }
                } else {
                    if (!scanner.hasNext()) {
                        scanner.close();
                        return;
                    }

                    scanner.next();
                }

                System.out.println(
                        "Invalid input. Try again:"
                );
            }

            // Convert the selected number into a list index
            boolean matched = game.playTurn(choice - 1);

            if (matched) {
                System.out.println("Matching pair found!");
            } else {
                System.out.println("No matching pair.");
            }

            if (!current.hasCards()) {
                System.out.println(
                        current.getName() + " has finished!"
                );
            }
        }

        // Game over
        System.out.println("\n===== GAME OVER =====");

        System.out.println(
                game.getLoser().getName()
                + " holds Schwarzer Peter and loses!"
        );

        scanner.close();
    }
}