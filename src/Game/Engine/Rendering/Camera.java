
package Game.Engine.Rendering;

import Game.Entities.Player;
import Utilities.GameConfig;

public class Camera {

    private float x;
    private float y;

    private int viewportWidth;
    private int viewportHeight;

    private boolean initialized;

    private final GameConfig config = GameConfig.get();

    public void setViewportSize(int width, int height) {
        viewportWidth = Math.max(0, width);
        viewportHeight = Math.max(0, height);

        initialized = false;
    }

    public void update(Player player, int worldWidth, int worldHeight, double deltaTime) {

        if (viewportWidth <= 0 || viewportHeight <= 0) {
            return;
        }

        // Center camera on player.
        float targetX = player.getX()
                + player.getDimension().width() / 2f
                - viewportWidth / 2f;

        float targetY = player.getY()
                + player.getDimension().height() / 2f
                - viewportHeight / 2f;

        // Keep camera inside world boundaries.
        if (config.clampCamera()) {
            targetX = clamp(targetX, worldWidth, viewportWidth);
            targetY = clamp(targetY, worldHeight, viewportHeight);
        }

        // Initialize camera at the correct position.
        if (!initialized) {
            x = targetX;
            y = targetY;

            initialized = true;
            return;
        }

        // Smooth camera interpolation.
        if (config.cameraSmoothing()) {
            double alpha = 1.0 - Math.exp(
                    -config.cameraFollowSpeed() * deltaTime
            );

            x += (targetX - x) * (float) alpha;
            y += (targetY - y) * (float) alpha;
        } else {
            x = targetX;
            y = targetY;
        }
    }

    private float clamp(float value, int worldSize, int viewportSize) {
        // Center smaller worlds inside the viewport.
        if (worldSize <= viewportSize) {
            return (worldSize - viewportSize) / 2f;
        }
        return Math.max(0, Math.min(value, worldSize - viewportSize));
    }

    // Whole-pixel positions for rendering.
    public int getRenderX() {
        return Math.round(x);
    }

    public int getRenderY() {
        return Math.round(y);
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public void reset() {
        initialized = false;
        x = 0;
        y = 0;
    }

    public int getViewportWidth() {
        return viewportWidth;
    }

    public int getViewportHeight() {
        return viewportHeight;
    }
}