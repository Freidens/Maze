package Game.Engine.Rendering;

import java.awt.*;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/** Final-frame CPU post-processing: warm grade, vignette and subtle distortion. */
public final class PostProcessingRenderer {
    private PostProcessingRenderer() {}

    public static void apply(Graphics2D g, int width, int height, double elapsedSeconds) {
        Graphics2D copy = (Graphics2D) g.create();
        try {
            g = copy;
            // Warm brown color grade, very low opacity to retain original palette.
            g.setComposite(AlphaComposite.SrcOver);
            g.setColor(new Color(105, 62, 25, 22));
            g.fillRect(0, 0, width, height);

            // Vignette: darker at the perimeter, transparent toward center.
            float radius = (float)(Math.max(width, height) * 0.72);
            g.setPaint(new RadialGradientPaint(
                    new Point2D.Float(width/2f, height/2f),
                    radius, new float[]{0f,0.58f,1f},
                    new Color[]{new Color(0,0,0,0),new Color(15,8,20,35),new Color(5,3,10,145)}));
            g.fillRect(0,0,width,height);

            // A faint moving magical distortion shimmer; no resampling or blur.
            int bandY = (int)((elapsedSeconds * 24) % Math.max(1, height));
            g.setColor(new Color(165,105,235,13));
            g.fillRect(0, bandY, width, 2);
        } finally {
            copy.dispose();
        }
    }
}
