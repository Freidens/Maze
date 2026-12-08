package UI.Components;

import java.awt.*;
import java.awt.image.BufferedImage;

public record Background(BufferedImage image) {
    public void renderBackground(Graphics2D g2) {
        int screenWidth = Toolkit.getDefaultToolkit().getScreenSize().width;
        int screenHeight = Toolkit.getDefaultToolkit().getScreenSize().height;

        double widthScale = (double) screenWidth / image.getWidth();
        double heightScale = (double) screenHeight / image.getHeight();

        double scale = Math.max(widthScale, heightScale);

        int scaledWidth = (int) (image.getWidth() * scale);
        int scaledHeight = (int) (image.getHeight() * scale);

        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
        );
        g2.drawImage(image, 0, 0, scaledWidth, scaledHeight, null);
    }
}
