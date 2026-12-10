package Game.Engine.Collision;

import Game.Entities.Entity;
import Game.Tiles.Tile;
import Utilities.Hitbox;

import java.awt.geom.Rectangle2D;

/**
 * Resolves entity movement against solid tile hitboxes.
 * Tile solid hitboxes are stored in world coordinates. Movement is resolved
 * one axis at a time, which allows the entity to slide along walls.
 */
public final class CollisionManager {

    private static final int SEARCH_MARGIN_TILES = 2;

    /** Set true temporarily to let the player pass through solid tile hitboxes. */
    private static final boolean DEBUG_DISABLE_SOLID_COLLISION = false;

    private final Tile[][] tiles;
    private final int worldWidth;
    private final int worldHeight;
    private final int tileSize;

    public CollisionManager(Tile[][] tiles, int mapWidth, int mapHeight, int tileSize) {
        if (tiles == null || tiles.length == 0 || tileSize <= 0) {
            throw new IllegalArgumentException("Invalid collision map.");
        }

        this.tiles = tiles;
        this.tileSize = tileSize;
        this.worldWidth = mapWidth * tileSize;
        this.worldHeight = mapHeight * tileSize;
    }

    /**
     * Moves the entity by the requested pixel amount.
     * Horizontal and vertical movement are resolved separately.
     */
    public void move(Entity entity, float dx, float dy) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity cannot be null.");
        }

        if (DEBUG_DISABLE_SOLID_COLLISION) {
            // Noclip debug mode: ignore tile hitboxes but keep the world bounds.
            Rectangle2D.Double current = getBounds(entity);
            double allowedX = clampX(current, dx);
            entity.setX((float) (entity.getX() + allowedX));

            current = getBounds(entity);
            double allowedY = clampY(current, dy);
            entity.setY((float) (entity.getY() + allowedY));
            return;
        }

        moveX(entity, dx);
        moveY(entity, dy);
    }

    private void moveX(Entity entity, float dx) {
        if (dx == 0) return;

        Rectangle2D.Double current = getBounds(entity);
        double allowed = clampX(current, dx);

        Rectangle2D.Double candidate = new Rectangle2D.Double(
                current.x + allowed,
                current.y,
                current.width,
                current.height
        );

        for (Hitbox solid : getNearbySolidHitboxes(current, candidate)) {
            Rectangle2D.Double obstacle = toRectangle(solid);

            // Do not trap an entity that starts overlapped; allow it to move out.
            if (!current.intersects(obstacle) && candidate.intersects(obstacle)) {
                if (allowed > 0) {
                    allowed = Math.min(allowed, obstacle.x - current.getMaxX());
                } else {
                    allowed = Math.max(allowed, obstacle.getMaxX() - current.x);
                }

                candidate.x = current.x + allowed;
            }
        }

        entity.setX((float) (entity.getX() + allowed));
    }

    private void moveY(Entity entity, float dy) {
        if (dy == 0) return;

        Rectangle2D.Double current = getBounds(entity);
        double allowed = clampY(current, dy);

        Rectangle2D.Double candidate = new Rectangle2D.Double(
                current.x,
                current.y + allowed,
                current.width,
                current.height
        );

        for (Hitbox solid : getNearbySolidHitboxes(current, candidate)) {
            Rectangle2D.Double obstacle = toRectangle(solid);

            if (!current.intersects(obstacle) && candidate.intersects(obstacle)) {
                if (allowed > 0) {
                    allowed = Math.min(allowed, obstacle.y - current.getMaxY());
                } else {
                    allowed = Math.max(allowed, obstacle.getMaxY() - current.y);
                }

                candidate.y = current.y + allowed;
            }
        }

        entity.setY((float) (entity.getY() + allowed));
    }

    private double clampX(Rectangle2D bounds, double dx) {
        double allowed = dx;

        if (bounds.getX() + allowed < 0) {
            allowed = -bounds.getX();
        }

        if (bounds.getMaxX() + allowed > worldWidth) {
            allowed = worldWidth - bounds.getMaxX();
        }

        return allowed;
    }

    private double clampY(Rectangle2D bounds, double dy) {
        double allowed = dy;

        if (bounds.getY() + allowed < 0) {
            allowed = -bounds.getY();
        }

        if (bounds.getMaxY() + allowed > worldHeight) {
            allowed = worldHeight - bounds.getMaxY();
        }

        return allowed;
    }

    private Rectangle2D.Double getBounds(Entity entity) {
        Hitbox hitbox = entity.getHitbox();

        return new Rectangle2D.Double(
                hitbox.getX(entity.getX()),
                hitbox.getY(entity.getY()),
                hitbox.dimension().width(),
                hitbox.dimension().height()
        );
    }

    private Rectangle2D.Double toRectangle(Hitbox hitbox) {
        return new Rectangle2D.Double(
                hitbox.position().x(),
                hitbox.position().y(),
                hitbox.dimension().width(),
                hitbox.dimension().height()
        );
    }

    /**
     * Looks only around the entity's current/proposed bounds.
     * The two-tile margin accounts for the current wall hitbox offset
     * in Level.initializeTiles().
     */
    private java.util.List<Hitbox> getNearbySolidHitboxes(
            Rectangle2D current,
            Rectangle2D candidate
    ) {
        int minTileX = (int) Math.floor(
                Math.min(current.getMinX(), candidate.getMinX()) / tileSize
        ) - SEARCH_MARGIN_TILES;

        int minTileY = (int) Math.floor(
                Math.min(current.getMinY(), candidate.getMinY()) / tileSize
        ) - SEARCH_MARGIN_TILES;

        int maxTileX = (int) Math.floor(
                Math.max(current.getMaxX(), candidate.getMaxX()) / tileSize
        ) + SEARCH_MARGIN_TILES;

        int maxTileY = (int) Math.floor(
                Math.max(current.getMaxY(), candidate.getMaxY()) / tileSize
        ) + SEARCH_MARGIN_TILES;

        java.util.ArrayList<Hitbox> nearby = new java.util.ArrayList<>();

        for (int y = Math.max(0, minTileY);
             y <= Math.min(tiles.length - 1, maxTileY); y++) {

            for (int x = Math.max(0, minTileX);
                 x <= Math.min(tiles[y].length - 1, maxTileX); x++) {

                Tile tile = tiles[y][x];

                Hitbox solid = tile.getSolidHitbox();
                if (solid != null) nearby.add(solid);
            }
        }

        return nearby;
    }
}