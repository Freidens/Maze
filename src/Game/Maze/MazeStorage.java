package Game.Maze;

import com.google.gson.*;
import java.awt.Point;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.regex.*;

public final class MazeStorage {
    private static final Path DIRECTORY = Paths.get("Files ni Jison", "level");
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
