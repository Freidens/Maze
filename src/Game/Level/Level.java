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
import java.util.HashMap;
import java.util.Map;

public class Level {

    private Dimension size;
    private Player player;

    private final Map<Integer, BufferedImage> tileImages = new HashMap<>();
    private double[][] tileMap;
    private final Tile[][] tiles;

    private final KeyboardInput input;
    private final Camera camera;
    private final CollisionManager collisionManager;

    public Level(int LevelID) {
        this.input = new KeyboardInput();
        this.camera = new Camera();
        initializeTileImages();
        initialize(LevelID);
        AutoTiler.Result autoTilerResult = AutoTiler.generate(tileMap);
        tiles = initializeTiles(autoTilerResult.spriteMap(), autoTilerResult.invalid());
        collisionManager = new CollisionManager(
                tiles,
                size.width(),
                size.height(),
                GameConfig.get().tileSize()
        );
        player.setCollisionManager(collisionManager);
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
        } finally {
            worldGraphics.dispose();
        }
    }

    public synchronized void updateLevel(double deltaTime) {
        player.updatePlayer(input);
        int tileSize = GameConfig.get().tileSize();
        int worldWidth = size.width() * tileSize;
        int worldHeight = size.height() * tileSize;
        camera.update(player, worldWidth, worldHeight, deltaTime);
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
                    int lowerHeight = tileSize * 12 / 16;
                    hitboxes = new Hitbox[] {
                            new Hitbox(
                                    position,
                                    new Dimension(tileSize, tileSize)
                            ),

                            new Hitbox(
                                    new Position(
                                            position.x(),
                                            position.y() + tileSize
                                    ),
                                    new Dimension(
                                            tileSize,
                                            lowerHeight
                                    )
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

    private void initialize(int LevelID) {
        String path = "Files ni Jison/level/level_" + LevelID + ".json";

        try (InputStream stream = getClass().getClassLoader()
                .getResourceAsStream(path)) {
            if (stream == null) throw new FileNotFoundException(path + " not found");

            JsonObject loader = JsonParser.parseReader(
                    new InputStreamReader(stream)
            ).getAsJsonObject();
            JsonObject size = loader.getAsJsonObject("size");
            JsonArray rows = loader.getAsJsonArray("tiles");
            JsonObject player = loader.getAsJsonObject("player");
            JsonObject position = player.getAsJsonObject("position");
            JsonObject dimension = player.getAsJsonObject("dimension");
            JsonObject hitbox = player.getAsJsonObject("hitbox");

            this.size = new Dimension(
                    size.get("width").getAsInt(),
                    size.get("height").getAsInt()
            );

            this.tileMap = new double[this.size.height()][this.size.width()];
            for (int y = 0; y < rows.size(); y++) {
                JsonArray columns = rows.get(y).getAsJsonArray();

                for (int x = 0; x < columns.size(); x++) {
                    tileMap[y][x] = columns.get(x).getAsDouble();
                }
            }

            this.player = new Player(
                    new Position(position.get("x").getAsInt(), position.get("y").getAsInt()),
                    new Dimension(dimension.get("width").getAsInt(), dimension.get("height").getAsInt()),
                    new Hitbox(
                            new Position(
                                    hitbox.get("xOffset").getAsInt(),
                                    hitbox.get("yOffset").getAsInt()
                            ),
                            new Dimension(
                                    hitbox.get("width").getAsInt(),
                                    hitbox.get("height").getAsInt()
                            )
                    ),
                    player.get("speed").getAsInt()
            );
        } catch (IOException e) {
            throw new RuntimeException("Failed to load level: " + LevelID, e);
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