package Game.Level;

import Game.Engine.Inputs.KeyboardInput;
import Game.Engine.Rendering.Camera;
import Game.Entities.Player;
import Game.Tiles.Tile;
import Game.Tiles.TileType;
import Utilities.Dimension;
import Utilities.Hitbox;
import Utilities.Position;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

public class Level {

    private Dimension size;
    private Player player;

    private final Map<Double, BufferedImage> tileImages = new HashMap<>();
    private double[][] tileMap;
    private final Tile[][] tiles;

    private final KeyboardInput input;
    private final Camera camera;

    private static final int TILE_SIZE = 16;

    public Level(int LevelID) {
        this.input = new KeyboardInput();
        this.camera = new Camera();
        initializeTileImages();
        initialize(LevelID);
        tiles = initializeTiles();
    }

    public synchronized void setViewportSize(int width, int height) {
        camera.setViewportSize(width, height);
    }

    public synchronized void renderLevel(Graphics2D g2) {
        Graphics2D worldGraphics = (Graphics2D) g2.create();

        try {
            worldGraphics.translate(-camera.getX(), -camera.getY());

            for (Tile[] tile : tiles) {
                for (Tile value : tile) {
                    value.renderBase(worldGraphics);
                }
            }

            player.renderPlayer(worldGraphics);

            for (Tile[] tile : tiles) {
                for (Tile value : tile) {
                    value.renderTop(worldGraphics);
                }
            }
        } finally {
            worldGraphics.dispose();
        }
    }

    public synchronized void updateLevel() {
        player.updatePlayer(input);

        int worldWidth = size.width() * TILE_SIZE;
        int worldHeight = size.height() * TILE_SIZE;

        camera.update(player, worldWidth, worldHeight);
    }

    private Tile[][] initializeTiles() {
        Tile[][] tile = new Tile[size.height()][size.width()];

        for (int y = 0; y < tile.length; y++) {
            for (int x = 0; x < tile[y].length; x++) {
                double current = tileMap[y][x];

                TileType type = (current <= 1) ? TileType.FLOOR : TileType.WALL;
                BufferedImage image = getTileImage(current);
                Dimension dimension = new Dimension(image.getWidth(), image.getHeight());
                Position position = (type == TileType.WALL)
                        ? new Position((x * 16), (y * 16))
                        : new Position((x * 16), ((y * 16) + 12));
                Hitbox[] hitbox = (type == TileType.WALL)
                        ? new Hitbox[]{
                        new Hitbox(position, new Dimension(16, 16)),
                        new Hitbox(
                                new Position(position.x(), position.y() + 16),
                                new Dimension(16, 12)
                            )
                        } : null;

                tile[y][x] = new Tile(
                        type,
                        image,
                        position,
                        dimension,
                        hitbox
                );
            }
        }

        return tile;
    }

    private BufferedImage getTileImage(double ID) {
        BufferedImage image = tileImages.get(ID);
        if (image == null) throw new IllegalArgumentException("Unknown tile ID: " + ID);
        return image;
    }

    private void initializeTileImages() {
        String path = "sprites/tiles/tiles.json";

        try (Reader reader = new FileReader(path)) {
            JsonObject loader = JsonParser.parseReader(reader).getAsJsonObject();

            loadTileCategory(loader.getAsJsonObject("floor"));
            loadTileCategory(loader.getAsJsonObject("wall"));

        } catch (IOException e) {
            throw new RuntimeException("Failed to load tile images", e);
        }
    }

    private void loadTileCategory(JsonObject category) throws IOException {
        for (var entry : category.entrySet()) {
            String base64 = entry.getValue().getAsString();
            byte[] bytes = Base64.getDecoder().decode(base64);

            try (ByteArrayInputStream input = new ByteArrayInputStream(bytes)) {
                BufferedImage image = ImageIO.read(input);
                if (image == null) throw new IOException("Invalid tile image: " + entry.getKey());
                tileImages.put(Double.parseDouble(entry.getKey()), image);
            }
        }
    }

    private void initialize(int LevelID) {
        String path = "Files ni Jison/level_" + LevelID + ".json";

        try (Reader reader = new FileReader(path)){
            JsonObject loader = JsonParser.parseReader(reader).getAsJsonObject();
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
            System.out.println(">> 'Level.java' cannot find the file: " + e.getMessage());
            System.exit(0);
        }
    }

    public KeyboardInput getInput() {
        return input;
    }
}
