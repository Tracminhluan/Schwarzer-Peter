package ui;

import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.Interpolator;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.Parent;
import javafx.util.Duration;

public final class CardAnimation {

    private CardAnimation() {
    }

    public static void playDraw(
            Node card, Runnable onFinished) {

        Scene scene = card.getScene();

        if (scene == null) {
            return;
        }

        Parent originalRoot = scene.getRoot();

        // Move the card downward
        TranslateTransition move = new TranslateTransition(
                Duration.millis(350), card
        );

        move.setByY(45);

        move.setInterpolator(Interpolator.EASE_BOTH);

        // Gradually fade out the card
        FadeTransition fade = new FadeTransition(
                Duration.millis(350), card
        );

        fade.setFromValue(card.getOpacity());
        fade.setToValue(0);

        // Play both animations simultaneously
        ParallelTransition animation =
                new ParallelTransition(move, fade);

        // Perform the game action after the animation
        animation.setOnFinished(e -> {

            // Check that the player is still on the same screen
            if (card.getScene() == scene
                    && scene.getRoot() == originalRoot) {

                onFinished.run();
            }
        });

        animation.play();
    }

    // Restore the card if the server rejects the request
    public static void reset(Node card) {

        card.setTranslateX(0);
        card.setTranslateY(0);
        card.setOpacity(1);
    }
}