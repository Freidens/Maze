
package Utilities;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public final class GameConfig {

    private static final String CONFIG_PATH = "config/game.json";

    private static final GameConfig INSTANCE = load();

    private final int tileSize;

    private final int virtualWidth;
    private final int virtualHeight;

    private final boolean integerScaling;

    private final boolean cameraSmoothing;
    private final double cameraFollowSpeed;
    private final boolean clampCamera;

    private final int updatesPerSecond;
    private final int framesPerSecond;
    private final int playerWidth;
    private final int playerHeight;
    private final int playerSpeed;

    private GameConfig(JsonObject json) {
        JsonObject world = json.getAsJsonObject("world");
        JsonObject display = json.getAsJsonObject("display");
        JsonObject camera = json.getAsJsonObject("camera");
        JsonObject game = json.getAsJsonObject("game");

        tileSize = world.get("tileSize").getAsInt();

        virtualWidth = display.get("virtualWidth").getAsInt();
        virtualHeight = display.get("virtualHeight").getAsInt();

        integerScaling = display.get("integerScaling").getAsBoolean();

        cameraSmoothing = camera.get("smoothing").getAsBoolean();
        cameraFollowSpeed = camera.get("followSpeed").getAsDouble();
        clampCamera = camera.get("clampToWorld").getAsBoolean();

        updatesPerSecond = game.get("updatesPerSecond").getAsInt();
        framesPerSecond = game.get("framesPerSecond").getAsInt();

        JsonObject player = json.getAsJsonObject("player");
        playerWidth = player.get("width").getAsInt();
        playerHeight = player.get("height").getAsInt();
        playerSpeed = player.get("speed").getAsInt();

        validate();
    }

    private static GameConfig load() {
        try (InputStream stream =GameConfig.class.getClassLoader()
                             .getResourceAsStream(CONFIG_PATH)) {

            if (stream == null) {
                throw new IOException("Configuration not found: " + CONFIG_PATH);
            }

            JsonObject json = JsonParser.parseReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8)
            ).getAsJsonObject();

            return new GameConfig(json);
        } catch (Exception e) {
            throw new RuntimeException(
                    "Failed to load game configuration.", e
            );
        }
    }

    private void validate() {
        if (tileSize <= 0 ||
                virtualWidth <= 0 ||
                virtualHeight <= 0 ||
                updatesPerSecond <= 0 ||
                framesPerSecond <= 0 ||
                playerWidth <= 0 || playerHeight <= 0 || playerSpeed <= 0 ||
                cameraFollowSpeed <= 0) {

            throw new IllegalArgumentException(
                    "Invalid values in game.json"
            );
        }
    }

    public static GameConfig get() {
        return INSTANCE;
    }

    public int tileSize() {
        return tileSize;
    }

    public int virtualWidth() {
        return virtualWidth;
    }

    public int virtualHeight() {
        return virtualHeight;
    }

    public boolean integerScaling() {
        return integerScaling;
    }

    public boolean cameraSmoothing() {
        return cameraSmoothing;
    }

    public double cameraFollowSpeed() {
        return cameraFollowSpeed;
    }

    public boolean clampCamera() {
        return clampCamera;
    }

    public int updatesPerSecond() {
        return updatesPerSecond;
    }

    public int framesPerSecond() {
        return framesPerSecond;
    }

    public int playerWidth() { return playerWidth; }
    public int playerHeight() { return playerHeight; }
    public int playerSpeed() { return playerSpeed; }
}