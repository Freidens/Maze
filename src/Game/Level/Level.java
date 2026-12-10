package Game.Level;

import Audio.AudioManager;

import Game.Engine.Inputs.KeyboardInput;
import Game.Engine.Collision.CollisionManager;
import Game.Engine.Rendering.Camera;
import Game.Engine.Rendering.LightingRenderer;
import Game.Engine.Rendering.ParticleSystem;
import Game.Engine.Rendering.PostProcessingRenderer;
import Game.Entities.Player;
import Game.Entities.Actions;
import Game.Maze.Model.Maze;
import Game.Tiles.Tile;
import Game.Tiles.TileType;
import Utilities.Dimension;
import Utilities.GameConfig;
import Utilities.Hitbox;
import Utilities.Position;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.awt.Point;

public class Level {

    // Set to false to hide collision hitboxes after debugging.
    private static final boolean DEBUG_HITBOXES = false;

    // Horizontal wall fade settings.
    private static final int OCCLUSION_RADIUS_TILES = 2;
    private static final float OCCLUSION_MIN_OPACITY = 0.25f;
    private static final float OCCLUSION_FADE_SPEED = 8.0f;

    private Dimension size;
    private Player player;
    private Point keyTile;
    private Point exitTile;
    private boolean keyCollected;
    private boolean levelWon;
    private enum CinematicState { ENTERING, PLAYING, EXITING, FINISHED }
    private CinematicState cinematicState = CinematicState.ENTERING;
    private float cinematicTargetX, cinematicTargetY;
    private double completionSeconds;
    private BufferedImage exitFloorImage;

    private BufferedImage[] floatingKeyFrames;
    private BufferedImage[] keyPickupFrames;
    private int keyAnimationFrame;
    private double keyAnimationTime;
    private boolean keyPickupAnimationStarted;
    private boolean keyPickupAnimationFinished;
    private static final double FLOATING_KEY_FRAME_TIME = 0.10;
    private static final double PICKUP_KEY_FRAME_TIME = 0.075;

    private final Map<Integer, BufferedImage> tileImages = new HashMap<>();
    private double[][] tileMap;
    private final Tile[][] tiles;

    private final KeyboardInput input;
    private final Camera camera;
    private final LightingRenderer lightingRenderer;
    private final ParticleSystem particleSystem = new ParticleSystem();
    private double effectTime;

    public Level(int levelID) {
        this(openCampaignLevel(levelID));
    }

    public Level(Path customLevelPath) {
        this(openCustomLevel(customLevelPath));
    }

    /** Loads a generated in-memory maze without writing a level file to disk. */
    public Level(Maze generatedMaze) {
        this(openGeneratedMaze(generatedMaze));
    }

    private static InputStream openGeneratedMaze(Maze maze) {
        if (maze == null) throw new IllegalArgumentException("Generated maze cannot be null.");
        JsonObject root = new JsonObject();
        JsonObject levelSize = new JsonObject();
        levelSize.addProperty("width", maze.getWidth());
        levelSize.addProperty("height", maze.getHeight());
        root.add("size", levelSize);

        JsonArray rows = new JsonArray();
        for (int y = 0; y < maze.getHeight(); y++) {
            JsonArray row = new JsonArray();
            for (int x = 0; x < maze.getWidth(); x++) row.add(maze.getCell(x, y));
            rows.add(row);
        }
        root.add("tiles", rows);

        JsonObject playerData = new JsonObject();
        playerData.add("spawn", pointToJson(maze.getStart()));
        root.add("player", playerData);
        root.add("key", pointToJson(maze.getKey()));
        root.add("exit", pointToJson(maze.getExit()));

        byte[] data = root.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return new ByteArrayInputStream(data);
    }

    private static JsonObject pointToJson(Point point) {
        if (point == null) throw new IllegalArgumentException("Generated maze objective is missing.");
        JsonObject json = new JsonObject();
        json.addProperty("x", point.x);
        json.addProperty("y", point.y);
        return json;
    }

    private Level(InputStream levelStream) {
        this.input = new KeyboardInput();
        this.camera = new Camera();
        this.lightingRenderer = new LightingRenderer(
                GameConfig.get().virtualWidth(), GameConfig.get().virtualHeight()
        );
        initializeTileImages();
        initializeKeyAnimations();
        initialize(levelStream);
        AutoTiler.Result floorResult = AutoTiler.generate(tileMap);
        double[][] renderTerrain = copyTerrain(tileMap);

        // Treat the exit as a wall only for visual auto-tiling. Its logical
        // terrain remains floor so the player can enter the gate trigger.
        if (exitTile != null) {
            int exitX = exitTile.x;
            int exitY = exitTile.y;
            exitFloorImage = getTileImage(floorResult.spriteMap()[exitY][exitX]);
            renderTerrain[exitY][exitX] = 2.0;
        }

        AutoTiler.Result autoTilerResult = AutoTiler.generate(renderTerrain);
        double[][] renderMap = autoTilerResult.spriteMap();
        if (exitTile != null) {
            int x = exitTile.x;
            int y = exitTile.y;
            int originalWallSprite = (int) Math.round(renderMap[y][x] * 10);
            renderMap[y][x] = AutoTiler.purpleCounterpart(originalWallSprite) / 10.0;
        }

        tiles = initializeTiles(renderMap, autoTilerResult.invalid());
        CollisionManager collisionManager = new CollisionManager(tiles, size.width(), size.height(), GameConfig.get().tileSize());
        player.setCollisionManager(collisionManager);
    }

    private static InputStream openCampaignLevel(int levelID) {
        String path = "level/level_" + levelID + ".json";
        InputStream stream = Level.class.getClassLoader().getResourceAsStream(path);
        if (stream == null) throw new IllegalArgumentException("Campaign level not found: " + path);
        return stream;
    }

    private static InputStream openCustomLevel(Path path) {
        try { return Files.newInputStream(path); }
        catch (IOException e) { throw new UncheckedIOException("Could not open custom maze: " + path, e); }
    }

    public synchronized void setViewportSize(int width, int height) {
        camera.setViewportSize(width, height);
    }


    public synchronized void renderLevel(Graphics2D g2) {
        Graphics2D worldGraphics = (Graphics2D) g2.create();

        try {
            worldGraphics.translate(-camera.getRenderX(), -camera.getRenderY());

            int[] bounds = getVisibleTileBounds();
            int startX = bounds[0];
            int startY = bounds[1];
            int endX = bounds[2];
            int endY = bounds[3];

            renderExitFloor(worldGraphics);

            for (int y = startY; y < endY; y++) {
                for (int x = startX; x < endX; x++) {
                    tiles[y][x].renderLowerLayer(worldGraphics);
                }
            }

            renderObjectives(worldGraphics);
            player.renderPlayer(worldGraphics);

            for (int y = startY; y < endY; y++) {
                for (int x = startX; x < endX; x++) {
                    tiles[y][x].renderUpperLayer(worldGraphics);
                }
            }

            particleSystem.render(worldGraphics);

            if (DEBUG_HITBOXES) {
                renderDebugHitboxes(worldGraphics, startX, startY, endX, endY);
            }
        } finally {
            worldGraphics.dispose();
        }

        // Composite lighting in virtual viewport coordinates, after camera translation.
        float playerCenterX = player.getX() + player.getDimension().width() / 2f
                - camera.getRenderX();
        float playerCenterY = player.getY() + player.getDimension().height() / 2f
                - camera.getRenderY();
        float purpleX = playerCenterX;
        float purpleY = playerCenterY;
        boolean showPurpleLight = keyTile != null && !keyCollected;
        Point purpleTarget = showPurpleLight ? keyTile : (keyCollected ? exitTile : null);
        showPurpleLight = purpleTarget != null;
        if (showPurpleLight) {
            int tileSize = GameConfig.get().tileSize();
            purpleX = purpleTarget.x * tileSize + tileSize / 2f - camera.getRenderX();
            purpleY = purpleTarget.y * tileSize + tileSize / 2f - camera.getRenderY();
        }
        lightingRenderer.render(g2, playerCenterX, playerCenterY,
                purpleX, purpleY, showPurpleLight);
        PostProcessingRenderer.apply(g2, GameConfig.get().virtualWidth(),
                GameConfig.get().virtualHeight(), effectTime);
    }

    public synchronized void updateLevel(double deltaTime) {
        if (cinematicState == CinematicState.FINISHED) return;
        if (cinematicState == CinematicState.ENTERING || cinematicState == CinematicState.EXITING) {
            updateCinematic(deltaTime);
        } else {
            player.updatePlayer(input, deltaTime);
        }
        effectTime += Math.max(0, deltaTime);
        particleSystem.update(deltaTime,
                player.getX() + player.getDimension().width() / 2f,
                player.getY() + player.getDimension().height() / 2f);
        if (cinematicState == CinematicState.PLAYING) {
            updateObjectiveProgress();
            // Count only active gameplay time, stopping on the exact update that
            // triggers the exit cinematic. GamePanel skips updates while paused.
            if (cinematicState == CinematicState.PLAYING) {
                completionSeconds += Math.max(0, deltaTime);
            }
        }
        updateKeyAnimation(deltaTime);
        updateTileOcclusion(deltaTime);

        int tileSize = GameConfig.get().tileSize();
        int worldWidth = size.width() * tileSize;
        int worldHeight = size.height() * tileSize;
        camera.update(player, worldWidth, worldHeight, deltaTime);
    }




    private void updateObjectiveProgress() {
        Rectangle playerBounds = player.getBounds();
        int tileSize = GameConfig.get().tileSize();

        if (!keyCollected && keyTile != null) {
            Rectangle keyBounds = new Rectangle(keyTile.x * tileSize, keyTile.y * tileSize, tileSize, tileSize);
            if (playerBounds.intersects(keyBounds)) {
                keyCollected = true;
                AudioManager.get().playEffect("sfx/key_pickup");
                if (exitTile != null) {
                    Tile exit = tiles[exitTile.y][exitTile.x];
                    exit.setVisible(false);
                    exit.setSolidCollisionEnabled(false);
                }
                keyPickupAnimationStarted = true;
                keyAnimationFrame = 0;
                keyAnimationTime = 0;
            }
        }

        if (keyCollected && exitTile != null) {
            Rectangle exitBounds = new Rectangle(exitTile.x * tileSize, exitTile.y * tileSize, tileSize, tileSize);
            if (playerBounds.intersects(exitBounds) && cinematicState == CinematicState.PLAYING) {
                beginExitCinematic();
            }
        }
    }

    private void updateKeyAnimation(double deltaTime) {
        if (keyTile == null || keyPickupAnimationFinished) return;

        keyAnimationTime += Math.max(0, deltaTime);
        double frameTime = keyPickupAnimationStarted
                ? PICKUP_KEY_FRAME_TIME
                : FLOATING_KEY_FRAME_TIME;
        int frameCount = keyPickupAnimationStarted
                ? keyPickupFrames.length
                : floatingKeyFrames.length;

        while (keyAnimationTime >= frameTime) {
            keyAnimationTime -= frameTime;
            keyAnimationFrame++;
            if (keyAnimationFrame >= frameCount) {
                if (keyPickupAnimationStarted) {
                    keyPickupAnimationFinished = true;
                    keyAnimationFrame = frameCount - 1;
                    return;
                }
                keyAnimationFrame = 0;
            }
        }
    }

    private double[][] copyTerrain(double[][] source) {
        double[][] copy = new double[source.length][];
        for (int y = 0; y < source.length; y++) copy[y] = source[y].clone();
        return copy;
    }

    private void renderExitFloor(Graphics2D g2) {
        if (exitTile == null || exitFloorImage == null) return;
        int tileSize = GameConfig.get().tileSize();
        int x = exitTile.x * tileSize;
        int y = exitTile.y * tileSize;

        // The normal floor is always underneath the temporary purple wall.
        g2.drawImage(exitFloorImage, x, y, tileSize, tileSize, null);
    }

    private void renderObjectives(Graphics2D g2) {
        int tileSize = GameConfig.get().tileSize();

        // Exit wall art is rendered by the regular Tile layers so it shares
        // the original wall's layering, occlusion, and hitbox geometry.

        // The floating loop plays until collection; the 64-frame pickup sequence
        // then plays once and naturally fades/transcends out.
        if (keyTile != null && !keyPickupAnimationFinished) {
            BufferedImage[] frames = keyPickupAnimationStarted ? keyPickupFrames : floatingKeyFrames;
            if (frames != null && frames.length > 0) {
                BufferedImage frame = frames[Math.min(keyAnimationFrame, frames.length - 1)];
                // The key occupies 64x64 world pixels, independent of tile size.
                int drawWidth = 64;
                int drawHeight = 64;
                int x = keyTile.x * tileSize + (tileSize - drawWidth) / 2;
                int y = keyTile.y * tileSize + (tileSize - drawHeight) / 2;
                g2.drawImage(frame, x, y, drawWidth, drawHeight, null);
            }
        }
    }

    private void initializeKeyAnimations() {
        floatingKeyFrames = loadFrames("sprites/keys/PurpleKeyFloating.png", 16, 1, 128, 96);
        keyPickupFrames = loadFrames("sprites/keys/PurpleKeyPickUp.png", 16, 4, 136, 181);
    }

    private BufferedImage[] loadFrames(String resourcePath, int columns, int rows, int frameWidth, int frameHeight) {
        try (InputStream stream = getClass().getClassLoader().getResourceAsStream(resourcePath)) {
            if (stream == null) throw new FileNotFoundException("Key animation not found: " + resourcePath);
            BufferedImage sheet = ImageIO.read(stream);
            if (sheet == null || sheet.getWidth() != columns * frameWidth || sheet.getHeight() != rows * frameHeight) {
                throw new IOException("Unexpected key spritesheet dimensions: " + resourcePath);
            }
            BufferedImage[] frames = new BufferedImage[columns * rows];
            for (int i = 0; i < frames.length; i++) {
                int column = i % columns;
                int row = i / columns;
                frames[i] = sheet.getSubimage(
                        column * frameWidth, row * frameHeight, frameWidth, frameHeight
                );
            }
            return frames;
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load key animation: " + resourcePath, e);
        }
    }

    public synchronized boolean isLevelWon() { return levelWon; }
    public synchronized boolean hasCollectedKey() { return keyCollected; }
    public synchronized String getObjectiveStatus() {
        if (levelWon) return "MAZE CLEARED!";
        return keyCollected ? "KEY FOUND - FIND THE EXIT" : "FIND THE KEY";
    }

    /**
     * Calculates target opacity for walls near an active occlusion hitbox,
     * then smoothly moves each tile's current opacity toward that target.
     */
    private void updateTileOcclusion(double deltaTime) {
        Rectangle playerBounds = player.getBounds();

        float[][] targetOpacities = new float[tiles.length][];
        for (int y = 0; y < tiles.length; y++) {
            targetOpacities[y] = new float[tiles[y].length];
            java.util.Arrays.fill(targetOpacities[y], 1.0f);
        }

        // Find every wall occlusion hitbox currently intersecting the player.
        for (int y = 0; y < tiles.length; y++) {
            for (int x = 0; x < tiles[y].length; x++) {
                Tile triggeredTile = tiles[y][x];
                Hitbox occlusion = triggeredTile.getOcclusionHitbox();

                if (occlusion == null) {
                    continue;
                }

                Rectangle occlusionBounds = new Rectangle(
                        (int) Math.round(occlusion.position().x()),
                        (int) Math.round(occlusion.position().y()),
                        occlusion.dimension().width(),
                        occlusion.dimension().height()
                );

                if (!playerBounds.intersects(occlusionBounds)) {
                    continue;
                }

                int firstX = Math.max(0, x - OCCLUSION_RADIUS_TILES);
                int lastX = Math.min(
                        tiles[y].length - 1,
                        x + OCCLUSION_RADIUS_TILES
                );

                for (int neighborX = firstX; neighborX <= lastX; neighborX++) {
                    Tile neighbor = tiles[y][neighborX];

                    if (neighbor.getType() != TileType.WALL
                            || hasWallAbove(neighborX, y)) {
                        continue;
                    }

                    int distance = Math.abs(neighborX - x);
                    float progress = (float) distance / OCCLUSION_RADIUS_TILES;
                    float opacity = OCCLUSION_MIN_OPACITY
                            + progress * (1.0f - OCCLUSION_MIN_OPACITY);

                    // Multiple active hitboxes combine using the lowest opacity.
                    targetOpacities[y][neighborX] = Math.min(
                            targetOpacities[y][neighborX],
                            opacity
                    );
                }
            }
        }

        // Frame-rate-independent smoothing. deltaTime is measured in seconds.
        float blend = (float) (1.0 - Math.exp(-OCCLUSION_FADE_SPEED
                * Math.max(0.0, deltaTime)));

        for (int y = 0; y < tiles.length; y++) {
            for (int x = 0; x < tiles[y].length; x++) {
                Tile tile = tiles[y][x];

                float currentOpacity = tile.getOpacity();
                float targetOpacity = targetOpacities[y][x];

                tile.setOpacity(
                        currentOpacity + (targetOpacity - currentOpacity) * blend
                );
            }
        }
    }

    /**
     * A wall is excluded from fading when another wall is directly above
     * or below it in the same column.
     */
    private boolean hasWallAbove(int x, int y) {
        return y > 0 && tiles[y - 1][x].getType() == TileType.WALL;
    }


    private void renderDebugHitboxes(
            Graphics2D g2,
            int startX,
            int startY,
            int endX,
            int endY
    ) {
        Stroke originalStroke = g2.getStroke();
        Color originalColor = g2.getColor();

        try {
            g2.setStroke(new BasicStroke(2f));

            for (int y = startY; y < endY; y++) {
                for (int x = startX; x < endX; x++) {
                    Tile tile = tiles[y][x];
                    Hitbox occlusion = tile.getOcclusionHitbox();
                    Hitbox solid = tile.getSolidHitbox();

                    // Blue: wall occlusion hitbox.
                    if (occlusion != null) {
                        g2.setColor(Color.BLUE);
                        g2.drawRect(
                                (int) Math.round(occlusion.position().x()),
                                (int) Math.round(occlusion.position().y()),
                                occlusion.dimension().width(),
                                occlusion.dimension().height()
                        );
                    }

                    // Yellow: wall solid/collision hitbox.
                    if (solid != null) {
                        g2.setColor(Color.YELLOW);
                        g2.drawRect(
                                (int) Math.round(solid.position().x()),
                                (int) Math.round(solid.position().y()),
                                solid.dimension().width(),
                                solid.dimension().height()
                        );
                    }
                }
            }

            // Red: player collision hitbox.
            Rectangle playerBounds = player.getBounds();
            g2.setColor(Color.RED);
            g2.drawRect(
                    playerBounds.x,
                    playerBounds.y,
                    playerBounds.width,
                    playerBounds.height
            );
        } finally {
            g2.setStroke(originalStroke);
            g2.setColor(originalColor);
        }
    }


    private Tile[][] initializeTiles(double[][] renderMap, boolean[][] invalid) {
        int tileSize = GameConfig.get().tileSize();
        Tile[][] result = new Tile[size.height()][size.width()];

        for (int y = 0; y < result.length; y++) {
            for (int x = 0; x < result[y].length; x++) {
                double terrain = tileMap[y][x];
                double spriteID = renderMap[y][x];

                // Gameplay type comes only from the original terrain map.
                boolean isExit = exitTile != null && exitTile.x == x && exitTile.y == y;
                TileType type = (terrain <= 1 && !isExit) ? TileType.FLOOR : TileType.WALL;
                BufferedImage image = invalid[y][x]
                        ? getTileImage(2.0)
                        : getTileImage(spriteID);

                Position position = new Position(
                        x * tileSize,
                        y * tileSize
                );

                Hitbox[] hitboxes = null;

                if (type == TileType.WALL) {
                    int upperHeight = tileSize * 8 / 16;
                    hitboxes = new Hitbox[] {
                            // Occlusion: 16x8 source pixels, scaled to tileSize.
                            new Hitbox(
                                    new Position(
                                            position.x(),
                                            position.y() - upperHeight
                                    ),
                                    new Dimension(tileSize, upperHeight)
                            ),

                            // Solid: starts at the tile's grid position.
                            new Hitbox(
                                    position,
                                    new Dimension(tileSize, tileSize)
                            )
                    };
                }

                result[y][x] = new Tile(
                        type,
                        image,
                        position,
                        tileSize,
                        hitboxes,
                        invalid[y][x]
                );

                if (isExit) {
                    result[y][x].setExitGate(true);
                    result[y][x].setSolidCollisionEnabled(true);
                    result[y][x].setVisible(true);
                }
            }
        }

        return result;
    }


    private BufferedImage getTileImage(double ID) {
        int key = (int) Math.round(ID * 10);
        BufferedImage image = tileImages.get(key);

        if (image == null) {
            throw new IllegalArgumentException("Unknown tile ID: " + ID);
        }

        return image;
    }

    private void initializeTileImages() {
        String path = "sprites/tiles/tiles.json";

        try (InputStream stream = getClass().getClassLoader()
                .getResourceAsStream(path)) {
            if (stream == null) throw new FileNotFoundException("tiles.json not found in resources");

            JsonObject loader = JsonParser.parseReader(
                    new InputStreamReader(stream)
            ).getAsJsonObject();

            String spritePath = loader.get("path").getAsString();

            JsonObject cell = loader.getAsJsonObject("cell");

            int cellWidth = cell.get("width").getAsInt();
            int cellHeight = cell.get("height").getAsInt();

            BufferedImage spriteSheet;

            try (InputStream imageStream = getClass().getClassLoader().getResourceAsStream(spritePath)) {
                if (imageStream == null) {
                    throw new FileNotFoundException(
                            "Spritesheet not found: " + spritePath
                    );
                }
                spriteSheet = ImageIO.read(imageStream);
            }

            loadTileCategory(
                    loader.getAsJsonObject("floor"),
                    spriteSheet,
                    cellWidth,
                    cellHeight
            );

            loadTileCategory(
                    loader.getAsJsonObject("wall"),
                    spriteSheet,
                    cellWidth,
                    cellHeight
            );

        } catch (IOException e) {
            throw new RuntimeException("Failed to load tile images", e);
        }
    }

    private void loadTileCategory(JsonObject category, BufferedImage spriteSheet, int cellWidth, int cellHeight) {
        JsonObject dimension = category.getAsJsonObject("dimension");

        int width = dimension.get("width").getAsInt();
        int height = dimension.get("height").getAsInt();

        JsonArray rows = category.getAsJsonArray("row");

        for (JsonElement element : rows) {
            int row = element.getAsInt();

            for (int column = 0; column < 10; column++) {
                int x = column * cellWidth;
                int y = row * cellHeight;

                if (x + width > spriteSheet.getWidth() || y + height > spriteSheet.getHeight()) {
                    throw new IllegalArgumentException(
                            "Sprite outside spritesheet: row=" + row +
                                    ", column=" + column
                    );
                }

                BufferedImage image = spriteSheet.getSubimage(
                        x,
                        y,
                        width,
                        height
                );

                int ID = (row * 10) + column;
                tileImages.put(ID, image);
            }
        }
    }

    private void initialize(InputStream stream) {
        try (InputStream inputStream = stream) {
            JsonObject loader = JsonParser.parseReader(new InputStreamReader(inputStream, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject levelSize = loader.getAsJsonObject("size");
            JsonArray rows = loader.getAsJsonArray("tiles");
            JsonObject playerData = loader.getAsJsonObject("player");
            JsonObject spawn = playerData.getAsJsonObject("spawn");
            int tileSize = GameConfig.get().tileSize();
            this.size = new Dimension(levelSize.get("width").getAsInt(), levelSize.get("height").getAsInt());
            this.tileMap = new double[this.size.height()][this.size.width()];
            for (int y = 0; y < rows.size(); y++) {
                JsonArray columns = rows.get(y).getAsJsonArray();
                for (int x = 0; x < columns.size(); x++) tileMap[y][x] = columns.get(x).getAsDouble();
            }

            Point spawnTile = readPoint(spawn);
            JsonObject exitData = loader.has("exit") ? loader.getAsJsonObject("exit")
                    : (loader.has("end") ? loader.getAsJsonObject("end") : null);
            if (exitData != null) exitTile = readPoint(exitData);
            if (loader.has("key")) keyTile = readPoint(loader.getAsJsonObject("key"));
            if (keyTile == null && exitTile != null) {
                List<Point> route = findRoute(spawnTile, exitTile);
                if (route.size() > 2) keyTile = route.get(route.size() / 2);
            }

            validateObjectiveTile(keyTile, "key");
            validateObjectiveTile(exitTile, "exit");

            GameConfig config = GameConfig.get();
            this.player = new Player(
                    new Position(spawnTile.x * tileSize, spawnTile.y * tileSize),
                    new Dimension(config.playerWidth(), config.playerHeight()),
                    config.playerSpeed()
            );
            configureEntryCinematic(spawnTile, tileSize);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load level data.", e);
        }
    }

    private void configureEntryCinematic(Point spawn, int tileSize) {
        float targetX = spawn.x * tileSize;
        float targetY = spawn.y * tileSize;
        cinematicTargetX = targetX;
        cinematicTargetY = targetY;
        int outside = tileSize + Math.max(player.getDimension().width(), player.getDimension().height());
        if (spawn.x == 0) {
            player.setX(-outside); player.setY(targetY);
        } else if (spawn.x == size.width() - 1) {
            player.setX(size.width() * tileSize + outside - player.getDimension().width()); player.setY(targetY);
        } else if (spawn.y == 0) {
            player.setX(targetX); player.setY(-outside);
        } else {
            player.setX(targetX); player.setY(size.height() * tileSize + outside - player.getDimension().height());
        }
    }

    private void beginExitCinematic() {
        input.clear();
        if (cinematicState == CinematicState.EXITING || cinematicState == CinematicState.FINISHED) return;
        cinematicState = CinematicState.EXITING;
        int tileSize = GameConfig.get().tileSize();
        int outside = tileSize + Math.max(player.getDimension().width(), player.getDimension().height());
        if (exitTile.x == 0) {
            cinematicTargetX = -outside;
            cinematicTargetY = player.getY();
        } else if (exitTile.x == size.width() - 1) {
            cinematicTargetX = size.width() * tileSize + outside;
            cinematicTargetY = player.getY();
        } else if (exitTile.y == 0) {
            cinematicTargetX = player.getX();
            cinematicTargetY = -outside;
        } else {
            cinematicTargetX = player.getX();
            cinematicTargetY = size.height() * tileSize + outside;
        }
    }

    private void updateCinematic(double deltaTime) {
        input.clear();
        float dx = cinematicTargetX - player.getX();
        float dy = cinematicTargetY - player.getY();
        float distance = (float) Math.hypot(dx, dy);
        float step = Math.max(1f, (float) (player.getSpeed() * 60.0 * deltaTime));
        if (distance <= step || distance == 0) {
            player.setX(cinematicTargetX);
            player.setY(cinematicTargetY);
            if (cinematicState == CinematicState.ENTERING) {
                cinematicState = CinematicState.PLAYING;
                completionSeconds = 0;
            } else if (cinematicState == CinematicState.EXITING) {
                cinematicState = CinematicState.FINISHED;
                levelWon = true;
            }
            player.updateCinematicAnimation(Actions.IDLE);
            return;
        }
        float vx = dx / distance;
        float vy = dy / distance;
        player.setX(player.getX() + vx * step);
        player.setY(player.getY() + vy * step);
        Actions action = Math.abs(dx) > Math.abs(dy)
                ? (dx < 0 ? Actions.MOVING_LEFT : Actions.MOVING_RIGHT)
                : (dy < 0 ? Actions.MOVING_UP : Actions.MOVING_DOWN);
        player.updateCinematicAnimation(action);
    }

    public double getCompletionSeconds() { return completionSeconds; }
    public boolean isCinematicActive() {
        return cinematicState == CinematicState.ENTERING || cinematicState == CinematicState.EXITING;
    }
    public boolean isFinished() { return cinematicState == CinematicState.FINISHED; }

    private Point readPoint(JsonObject point) {
        return new Point(point.get("x").getAsInt(), point.get("y").getAsInt());
    }

    private void validateObjectiveTile(Point point, String name) {
        if (point == null) return;
        if (point.x < 0 || point.y < 0 || point.x >= size.width() || point.y >= size.height()) {
            throw new IllegalArgumentException("The " + name + " position is outside the level.");
        }
        if (tileMap[point.y][point.x] > 1) {
            throw new IllegalArgumentException("The " + name + " must be placed on a walkable floor tile.");
        }
    }

    private List<Point> findRoute(Point start, Point end) {
        if (start == null || end == null) return Collections.emptyList();
        boolean[][] visited = new boolean[size.height()][size.width()];
        Point[][] previous = new Point[size.height()][size.width()];
        ArrayDeque<Point> queue = new ArrayDeque<>();
        queue.add(start);
        visited[start.y][start.x] = true;
        int[][] directions = {{0,-1},{1,0},{0,1},{-1,0}};
        while (!queue.isEmpty()) {
            Point current = queue.removeFirst();
            if (current.equals(end)) {
                List<Point> route = new ArrayList<>();
                for (Point point = end; point != null; point = previous[point.y][point.x]) route.add(point);
                Collections.reverse(route);
                return route;
            }
            for (int[] direction : directions) {
                int x = current.x + direction[0], y = current.y + direction[1];
                if (x < 0 || y < 0 || x >= size.width() || y >= size.height()
                        || visited[y][x] || tileMap[y][x] > 1) continue;
                visited[y][x] = true;
                previous[y][x] = current;
                queue.addLast(new Point(x, y));
            }
        }
        return Collections.emptyList();
    }

    private int[] getVisibleTileBounds() {
        int tileSize = GameConfig.get().tileSize();
        int startX = (int) Math.floor(camera.getX() / tileSize);
        int startY = (int) Math.floor(camera.getY() / tileSize) - 1;
        int endX = (int) Math.ceil(
                (camera.getX() + camera.getViewportWidth()) / tileSize
        );
        int endY = (int) Math.ceil(
                (camera.getY() + camera.getViewportHeight()
                        + (double) (tileSize * 12) / 16)
                        / tileSize
        );

        startX = Math.max(0, startX);
        startY = Math.max(0, startY);

        endX = Math.min(size.width(), endX);
        endY = Math.min(size.height(), endY);

        return new int[] {startX, startY, endX, endY};
    }


    public KeyboardInput getInput() {
        return input;
    }
}