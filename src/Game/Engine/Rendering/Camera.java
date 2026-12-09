
package Game.Engine.Rendering;

import Game.Entities.Player;

public class Camera {

    private float x;
    private float y;

    private int viewportWidth;
    private int viewportHeight;

    private boolean initialized = false;

    private static final float SMOOTHING = 0.12f;

    public void setViewportSize(int width, int height) {
        viewportWidth = Math.max(0, width);
        viewportHeight = Math.max(0, height);
    }

    public void update(Player player, int worldWidth, int worldHeight) {
        if (viewportWidth <= 0 || viewportHeight <= 0) {
            return;
        }

        // Target the center of the player.
        float targetX = player.getX()
                + player.getDimension().width() / 2f
                - viewportWidth / 2f;

        float targetY = player.getY()
                + player.getDimension().height() / 2f
                - viewportHeight / 2f;

        // Prevent the camera from showing outside the level.
        targetX = clamp(targetX, worldWidth, viewportWidth);
        targetY = clamp(targetY, worldHeight, viewportHeight);

        // Initialize camera directly at its target.
        if (!initialized) {
            x = targetX;
            y = targetY;
            initialized = true;
            return;
        }

        // Smoothly follow the player.
        x += (targetX - x) * SMOOTHING;
        y += (targetY - y) * SMOOTHING;
    }

    private float clamp(float value, int worldSize, int viewportSize) {
        if (worldSize <= viewportSize) {
            return (worldSize - viewportSize) / 2f;
        }

        return Math.max(0, Math.min(value, worldSize - viewportSize));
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
}