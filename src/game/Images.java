package game;

import java.net.URL;

import javafx.scene.image.Image;

/**
 * Loads images from the classpath. A file that cannot be loaded answers
 * {@code null} instead of throwing, so a missing image never stops the game.
 */
final class Images {

    private Images() {
        // Static procedures only.
    }

    /**
     * Loads an image from the classpath.
     *
     * @param path absolute path inside the classpath, extension included
     * @return the image, or {@code null} when it cannot be loaded
     */
    static Image load(String path) {
        try {
            URL resource = Images.class.getResource(path);
            if (resource != null) {
                return new Image(resource.toExternalForm());
            }
            System.err.println("Warning: image not found on the classpath: " + path);
        } catch (RuntimeException e) {
            System.err.println("Warning: could not load image " + path + ": " + e.getMessage());
        }
        return null;
    }
}