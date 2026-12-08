package Utilities;

import Game.Entities.Actions;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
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
        try {
            BufferedImage image = ImageIO.read(Path.of(filePath).toFile());

            int spriteSize = 32;
            int animationCount = image.getWidth() / spriteSize;
            int actionCount = Actions.values().length;

            for (int i = 0; i < actionCount; i++) {
                BufferedImage[] images = new BufferedImage[animationCount];

                for (int j = 0; j < animationCount; j++) {
                    images[j] = image.getSubimage(
                            (j * spriteSize),
                            (i * spriteSize),
                            spriteSize,
                            spriteSize
                    );
                }

                action.put(Actions.values()[i], images);
            }
        } catch (IOException e) {
            System.out.println(">> 'ActionFactory.java' loadAnimations() error: " + e.getMessage());
            System.exit(0);
        }
    }

    public BufferedImage[] getAction(Actions action) {
        return this.action.get(action);
    }
}