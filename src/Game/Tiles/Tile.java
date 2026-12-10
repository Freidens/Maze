package Game.Tiles;

import Utilities.Hitbox;
import Utilities.Position;

import java.awt.*;
import java.awt.image.BufferedImage;

public class Tile {

    private static final int SOURCE_TILE_SIZE = 16;
    private static final int SOURCE_LOWER_HEIGHT = 12;

    private final TileType type;

    private final BufferedImage upperSectionImage;
    private final BufferedImage lowerSectionImage;

    private final Position position;
    private final int tileSize;

    private final Hitbox solidHitbox;
    private final Hitbox occlusionHitbox;
    private boolean solidCollisionEnabled = true;
    private boolean visible = true;
    private boolean exitGate;

    private float opacity = 1.0f;
    private final boolean debugInvalid;

    public Tile(TileType type, BufferedImage sprite, Position position, int tileSize, Hitbox[] hitboxes) {
        this(type, sprite, position, tileSize, hitboxes, false);
    }

    public Tile(TileType type, BufferedImage sprite, Position position, int tileSize, Hitbox[] hitboxes, boolean debugInvalid) {
        this.type = type;
        this.position = position;
        this.tileSize = tileSize;
        this.debugInvalid = debugInvalid;

        if (sprite.getWidth() != SOURCE_TILE_SIZE) {
            throw new IllegalArgumentException(
                    "Unexpected tile width: " + sprite.getWidth()
            );
        }

        this.upperSectionImage = sprite.getSubimage(
                0, 0,
                SOURCE_TILE_SIZE,
                SOURCE_TILE_SIZE
        );

        BufferedImage lower = null;

        if (type == TileType.WALL
                && sprite.getHeight() >= SOURCE_TILE_SIZE + SOURCE_LOWER_HEIGHT) {

            BufferedImage candidate = sprite.getSubimage(
                    0,
                    SOURCE_TILE_SIZE,
                    SOURCE_TILE_SIZE,
                    SOURCE_LOWER_HEIGHT
            );

            if (hasVisiblePixels(candidate)) {
                lower = candidate;
            }
        }

        this.lowerSectionImage = lower;

        if (hitboxes != null && type == TileType.WALL) {
            // Occlusion: 16x12 at (0, 0); solid: 16x16 at (0, 12), scaled to tileSize.
            this.occlusionHitbox = hitboxes[0];
            this.solidHitbox = hitboxes[1];
        } else {
            this.occlusionHitbox = null;
            this.solidHitbox = null;
        }
    }

    private boolean hasVisiblePixels(BufferedImage image) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    public void renderLowerLayer(Graphics2D g2) {
        if (!visible) return;
        int x = (int) position.x();
        int y = (int) position.y();

        if (debugInvalid) {
            Composite original = g2.getComposite();
            try {
                g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.75f));
                g2.setColor(Color.RED);
                g2.fillRect(x, y, tileSize, tileSize);
            } finally {
                g2.setComposite(original);
            }
            return;
        }

        if (type == TileType.FLOOR) {
            g2.drawImage(
                    upperSectionImage,
                    x,
                    y,
                    tileSize,
                    tileSize,
                    null
            );
            return;
        }

        if (lowerSectionImage == null) {
            return;
        }

        int lowerOffset = tileSize / 4;
        int lowerHeight = tileSize * 12 / 16;

        g2.drawImage(
                lowerSectionImage,
                x,
                y + lowerOffset,
                tileSize,
                lowerHeight,
                null
        );
    }

    public void renderUpperLayer(Graphics2D g2) {
        if (!visible || debugInvalid || type != TileType.WALL) {
            return;
        }

        int x = (int) position.x();
        int y = (int) position.y() - tileSize * 12 / 16;

        if (opacity >= 1.0f) {
            g2.drawImage(
                    upperSectionImage,
                    x,
                    y,
                    tileSize,
                    tileSize,
                    null
            );
            return;
        }

        Composite original = g2.getComposite();
        try {
            g2.setComposite(
                    AlphaComposite.getInstance(
                            AlphaComposite.SRC_OVER,
                            opacity
                    )
            );

            g2.drawImage(
                    upperSectionImage,
                    x,
                    y,
                    tileSize,
                    tileSize,
                    null
            );
        } finally {
            g2.setComposite(original);
        }
    }

    public TileType getType() {
        return type;
    }

    public Hitbox getSolidHitbox() {
        return solidCollisionEnabled ? solidHitbox : null;
    }

    public void setSolidCollisionEnabled(boolean enabled) {
        this.solidCollisionEnabled = enabled;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public void setExitGate(boolean exitGate) {
        this.exitGate = exitGate;
    }

    public boolean isExitGate() {
        return exitGate;
    }

    public Rectangle getWorldBounds() {
        return new Rectangle((int) position.x(), (int) position.y(), tileSize, tileSize);
    }

    public Hitbox getOcclusionHitbox() {
        return occlusionHitbox;
    }

    public void setOpacity(float opacity) {
        this.opacity = Math.max(0f, Math.min(1f, opacity));
    }

    public float getOpacity() {
        return opacity;
    }
}