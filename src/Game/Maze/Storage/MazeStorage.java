package Game.Maze.Storage;

import com.google.gson.*;
import Game.Maze.Model.Maze;
import java.awt.Point;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.regex.*;

public final class MazeStorage {
    private static final Path DIRECTORY = storageDirectory();

    /** Writable custom levels: project/GameData in development, AppData when packaged. */
    private static Path storageDirectory() {
        try {
            boolean runningFromJar = MazeStorage.class.getProtectionDomain().getCodeSource()
                    .getLocation().toURI().getPath().toLowerCase().endsWith(".jar");
            if (runningFromJar) {
                String appData = System.getenv("APPDATA");
                Path base = appData == null || appData.isBlank()
                        ? Paths.get(System.getProperty("user.home"), ".stacknseek")
                        : Paths.get(appData, "STACKNSEEK");
                return base.resolve("level");
            }
        } catch (Exception ignored) { }
        return Paths.get(System.getProperty("user.dir"), "GameData", "level");
    }

    public static Path getDirectory() { return DIRECTORY; }
    private static final Pattern LEVEL_FILE = Pattern.compile("level_(\\d+)\\.json");
    private MazeStorage() {}

    public static int saveNew(Maze maze) throws IOException {
        Files.createDirectories(DIRECTORY);
        int id = nextIdentifier();
        JsonObject root = new JsonObject();
        root.addProperty("width", maze.getWidth());
        root.addProperty("height", maze.getHeight());
        addPoint(root, "start", maze.getStart());
        addPoint(root, "end", maze.getEnd());
        JsonArray rows = new JsonArray();
        for (int y = 0; y < maze.getHeight(); y++) {
            JsonArray row = new JsonArray();
            for (int x = 0; x < maze.getWidth(); x++) row.add(maze.getCell(x, y));
            rows.add(row);
        }
        root.add("tiles", rows);
        Path target = DIRECTORY.resolve("level_" + id + ".json");
        Files.writeString(target, new GsonBuilder().setPrettyPrinting().create().toJson(root), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        return id;
    }

    private static void addPoint(JsonObject root, String name, Point point) {
        if (point == null) return;
        JsonObject value = new JsonObject();
        value.addProperty("x", point.x);
        value.addProperty("y", point.y);
        root.add(name, value);
    }

    private static int nextIdentifier() throws IOException {
        int max = 0;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(DIRECTORY, "level_*.json")) {
            for (Path file : files) {
                Matcher matcher = LEVEL_FILE.matcher(file.getFileName().toString());
                if (matcher.matches()) max = Math.max(max, Integer.parseInt(matcher.group(1)));
            }
        }
        return max + 1;
    }
}
