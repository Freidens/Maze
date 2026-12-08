package Game.Tiles;

import Utilities.Dimension;
import Utilities.Hitbox;
import Utilities.Position;

import java.awt.*;
import java.awt.image.BufferedImage;

public class Tile {

    private final TileType type;

    private final BufferedImage top;
    private final BufferedImage base;

    private final Position position;
    private final Dimension dimension;

    private final Hitbox solidHitbox;
    private final Hitbox occlusionHitbox;

    private float opacity;

    public Tile(TileType type, BufferedImage tile, Position position, Dimension dimension, Hitbox[] hitbox) {
        this.type = type;

        this.position = position;
        this.dimension = dimension;

        if (hitbox != null && type == TileType.WALL) {
            this.occlusionHitbox = hitbox[0];
            this.solidHitbox = hitbox[1];
            this.top = tile.getSubimage(0, 0, 16, 16);
            this.base = tile.getSubimage(0, 16, 16, 12);
        } else {
            this.solidHitbox = null;
            this.occlusionHitbox = null;
            this.top = null;
            this.base = tile;
        }

        this.opacity = 1.0f;
    }

    public void renderTop(Graphics2D g2) {
        if (top == null) return;

        Composite original = g2.getComposite();

        try {
            g2.setComposite(
                    AlphaComposite.getInstance(
                            AlphaComposite.SRC_OVER,
                            opacity
                    )
            );

            g2.drawImage(
                    top,
                    (int) occlusionHitbox.position().x(),
                    (int) occlusionHitbox.position().y(),
                    occlusionHitbox.dimension().width(),
                    occlusionHitbox.dimension().height(),
                    null
            );
        } finally {
            g2.setComposite(original);
        }
    }

    public void renderBase(Graphics2D g2) {
        if (type == TileType.FLOOR) {
            g2.drawImage(
                    base,
                    (int) position.x(),
                    (int) position.y(),
                    dimension.width(),
                    dimension.height(),
                    null
            );
        } else {
            g2.drawImage(
                    base,
                    (int) solidHitbox.position().x(),
                    (int) solidHitbox.position().y(),
                    solidHitbox.dimension().width(),
                    solidHitbox.dimension().height(),
                    null
            );
        }
    }

    public void setOpacity(float opacity) {
        this.opacity = Math.max(0f, Math.min(1f, opacity));
    }
}
