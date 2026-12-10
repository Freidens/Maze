package Game.Engine.Rendering;

import java.awt.*;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * CPU-based darkness and radial-light compositor for the pixel-art renderer.
 * Coordinates passed to render are viewport/screen coordinates.
 */
public final class LightingRenderer {
    private static final int DARKNESS_ALPHA = 218;
    private static final int PLAYER_RADIUS = 190;
    private static final int TORCH_RADIUS = 135;

    private final BufferedImage darkness;

    public LightingRenderer(int width, int height) {
        darkness = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    }

    public void render(Graphics2D target, float playerX, float playerY,
                       float purpleX, float purpleY, boolean showPurpleLight) {
        Graphics2D mask = darkness.createGraphics();
        try {
            mask.setComposite(AlphaComposite.Clear);
            mask.fillRect(0, 0, darkness.getWidth(), darkness.getHeight());
            mask.setComposite(AlphaComposite.Src);
            mask.setColor(new Color(0, 0, 0, DARKNESS_ALPHA));
            mask.fillRect(0, 0, darkness.getWidth(), darkness.getHeight());

            // Carve a soft warm pool around Lumi.
            mask.setComposite(AlphaComposite.DstOut);
            mask.setPaint(new RadialGradientPaint(
                    new Point2D.Float(playerX, playerY), PLAYER_RADIUS,
                    new float[]{0f, 0.55f, 1f},
                    new Color[]{new Color(255,255,255,255),
                            new Color(255,255,255,150), new Color(255,255,255,0)}));
            mask.fillOval(Math.round(playerX-PLAYER_RADIUS), Math.round(playerY-PLAYER_RADIUS),
                    PLAYER_RADIUS*2, PLAYER_RADIUS*2);

            if (showPurpleLight) {
                mask.setPaint(new RadialGradientPaint(
                        new Point2D.Float(purpleX, purpleY), TORCH_RADIUS,
                        new float[]{0f, 0.6f, 1f},
                        new Color[]{new Color(255,255,255,220),
                                new Color(255,255,255,100), new Color(255,255,255,0)}));
                mask.fillOval(Math.round(purpleX-TORCH_RADIUS), Math.round(purpleY-TORCH_RADIUS),
                        TORCH_RADIUS*2, TORCH_RADIUS*2);
            }
        } finally {
            mask.dispose();
        }
        target.drawImage(darkness, 0, 0, null);

        // Colored light bloom is deliberately subtle to preserve pixel-art contrast.
        Graphics2D glow = (Graphics2D) target.create();
        try {
            glow.setComposite(AlphaComposite.SrcOver);
            glow.setPaint(new RadialGradientPaint(
                    new Point2D.Float(playerX, playerY), PLAYER_RADIUS,
                    new float[]{0f, 0.65f, 1f},
                    new Color[]{new Color(255,190,95,48),
                            new Color(255,150,65,18), new Color(255,150,65,0)}));
            glow.fillOval(Math.round(playerX-PLAYER_RADIUS), Math.round(playerY-PLAYER_RADIUS),
                    PLAYER_RADIUS*2, PLAYER_RADIUS*2);
            if (showPurpleLight) {
                glow.setPaint(new RadialGradientPaint(
                        new Point2D.Float(purpleX, purpleY), TORCH_RADIUS,
                        new float[]{0f, 0.6f, 1f},
                        new Color[]{new Color(170,90,255,52),
                                new Color(130,60,220,18), new Color(130,60,220,0)}));
                glow.fillOval(Math.round(purpleX-TORCH_RADIUS), Math.round(purpleY-TORCH_RADIUS),
                        TORCH_RADIUS*2, TORCH_RADIUS*2);
            }
        } finally {
            glow.dispose();
        }
    }
}
