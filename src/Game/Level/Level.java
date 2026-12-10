package Game.Level;

import Game.Engine.Inputs.KeyboardInput;
import Game.Engine.Collision.CollisionManager;
import Game.Engine.Rendering.Camera;
import Game.Entities.Player;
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

public class Level {

    // Set to false to hide collision hitboxes after debugging.
    private static final boolean DEBUG_HITBOXES = true;

    // Horizontal wall fade settings.
    private static final int OCCLUSION_RADIUS_TILES = 2;
    private static final float OCCLUSION_MIN_OPACITY = 0.25f;
    private static final float OCCLUSION_FADE_SPEED = 8.0f;

    private Dimension size;
    private Player player;

    private final Map<Integer, BufferedImage> tileImages = new HashMap<>();
    private double[][] tileMap;
    private final Tile[][] tiles;

    private final KeyboardInput input;
    private final Camera camera;

    public Level(int levelID) {
        this(openCampaignLevel(levelID));
    }

    public Level(Path customLevelPath) {
        this(openCustomLevel(customLevelPath));
    }

    private Level(InputStream levelStream) {
        this.input = new KeyboardInput();
        this.camera = new Camera();
        initializeTileImages();
        initialize(levelStream);
        AutoTiler.Result autoTilerResult = AutoTiler.generate(tileMap);
        tiles = initializeTiles(autoTilerResult.spriteMap(), autoTilerResult.invalid());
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

            for (int y = startY; y < endY; y++) {
                for (int x = startX; x < endX; x++) {
                    tiles[y][x].renderLowerLayer(worldGraphics);
                }
            }

            player.renderPlayer(worldGraphics);

            for (int y = startY; y < endY; y++) {
                for (int x = startX; x < endX; x++) {
                    tiles[y][x].renderUpperLayer(worldGraphics);
                }
            }

            if (DEBUG_HITBOXES) {
                renderDebugHitboxes(worldGraphics, startX, startY, endX, endY);
            }
        } finally {
            worldGraphics.dispose();
        }
    }

    public synchronized void updateLevel(double deltaTime) {
        player.updatePlayer(input);
        updateTileOcclusion(deltaTime);

        int tileSize = GameConfig.get().tileSize();
        int worldWidth = size.width() * tileSize;
        int worldHeight = size.height() * tileSize;
        camera.update(player, worldWidth, worldHeight, deltaTime);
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
                TileType type = (terrain <= 1) ? TileType.FLOOR : TileType.WALL;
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
            for (int y=0; y<rows.size(); y++) {
                JsonArray columns = rows.get(y).getAsJsonArray();
                for (int x=0; x<columns.size(); x++) tileMap[y][x] = columns.get(x).getAsDouble();
            }
            GameConfig config = GameConfig.get();
            this.player = new Player(
                    new Position(spawn.get("x").getAsDouble() * tileSize, spawn.get("y").getAsDouble() * tileSize),
                    new Dimension(config.playerWidth(), config.playerHeight()),
                    config.playerSpeed()
            );
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load level data.", e);
        }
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