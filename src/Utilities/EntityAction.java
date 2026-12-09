package Utilities;

import Game.Entities.Actions;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class EntityAction {

    private final Map<Actions, BufferedImage[]> action;

    public EntityAction(String filePath) {
        action = new HashMap<>();
        loadAnimations(filePath);
    }

    private void loadAnimations(String filePath) {
        try (InputStream stream = getClass().getClassLoader()
                .getResourceAsStream(filePath)) {
            if (stream == null) throw new IOException("Resource not found: " + filePath);

            BufferedImage image = ImageIO.read(stream);

            if (image == null) {
                throw new IOException("Invalid image file: " + filePath);
            }

            int spriteSize = 64;
            int animationCount = image.getWidth() / spriteSize;
            int actionCount = Actions.values().length;

            if (image.getHeight() < actionCount * spriteSize) {
                throw new IOException("Spritesheet does not contain enough animation rows.");
            }

            for (int i = 0; i < actionCount; i++) {
                BufferedImage[] images = new BufferedImage[animationCount];

                for (int j = 0; j < animationCount; j++) {
                    images[j] = image.getSubimage(
                            j * spriteSize,
                            i * spriteSize,
                            spriteSize,
                            spriteSize
                    );
                }

                action.put(Actions.values()[i], images);
            }
        } catch (IOException e) {
            throw new RuntimeException(
                    "EntityAction.java loadAnimations() error", e
            );
        }
    }

    public BufferedImage[] getAction(Actions action) {
        return this.action.get(action);
    }
}