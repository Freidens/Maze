package Game.Maze.Storage;

import Game.Maze.Model.Maze;
import Game.Maze.Solver.MazeSolver;
import com.google.gson.*;
import java.awt.Point;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** Persistent storage for user-created mazes. */
public final class MazeStorage {
    private static final Path DIRECTORY = storageDirectory();
    private static final Pattern LEVEL_FILE = Pattern.compile("level_(\\d+)\\.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private MazeStorage() {}

    private static Path storageDirectory() {
        try {
            boolean jar = MazeStorage.class.getProtectionDomain().getCodeSource().getLocation().toURI().getPath().toLowerCase().endsWith(".jar");
            if (jar) {
                String appData = System.getenv("APPDATA");
                Path base = appData == null || appData.isBlank() ? Paths.get(System.getProperty("user.home"), ".stacknseek") : Paths.get(appData, "STACKNSEEK");
                return base.resolve("level");
            }
        } catch (Exception ignored) { }
        return Paths.get(System.getProperty("user.dir"), "GameData", "level");
    }

    public static Path getDirectory() { return DIRECTORY; }
    public static List<Integer> listMazeIds() throws IOException {
        Files.createDirectories(DIRECTORY);
        List<Integer> ids = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(DIRECTORY, "level_*.json")) {
            for (Path file : files) {
                Matcher m = LEVEL_FILE.matcher(file.getFileName().toString());
                if (m.matches()) ids.add(Integer.parseInt(m.group(1)));
            }
        }
        ids.sort(Integer::compareTo);
        return ids;
    }
    public static Path getPath(int id) { return DIRECTORY.resolve("level_" + id + ".json"); }
    public static JsonObject readLevel(int id) throws IOException {
        Path path = getPath(id);
        JsonObject root = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
        if (!root.has("size")) {
            // Upgrade Phase 2.x custom-maze files to the shared campaign level schema.
            JsonObject upgraded = new JsonObject();
            upgraded.addProperty("LevelID", id);
            JsonObject size = new JsonObject();
            size.addProperty("width", root.get("width").getAsInt());
            size.addProperty("height", root.get("height").getAsInt());
            upgraded.add("size", size);
            upgraded.add("tiles", root.getAsJsonArray("tiles"));
            JsonObject player = new JsonObject();
            JsonObject spawn = root.has("start") ? root.getAsJsonObject("start") : new JsonObject();
            if (!root.has("start")) { spawn.addProperty("x", 1); spawn.addProperty("y", 0); }
            player.add("spawn", spawn);
            upgraded.add("player", player);
            if (root.has("end")) upgraded.add("end", root.get("end"));
            Files.writeString(path, GSON.toJson(upgraded), StandardCharsets.UTF_8, StandardOpenOption.TRUNCATE_EXISTING);
            return upgraded;
        }
        return root;
    }
    public static Maze loadMaze(int id) throws IOException {
        JsonObject root = readLevel(id);
        JsonObject size = root.getAsJsonObject("size");
        JsonArray rows = root.getAsJsonArray("tiles");
        Maze maze = new Maze(size.get("width").getAsInt(), size.get("height").getAsInt());
        int[][] cells = new int[maze.getHeight()][maze.getWidth()];
        for (int y=0; y<maze.getHeight(); y++) for (int x=0; x<maze.getWidth(); x++) cells[y][x] = rows.get(y).getAsJsonArray().get(x).getAsInt();
        maze.restoreCells(cells);
        maze.setStart(readPoint(root.getAsJsonObject("player").getAsJsonObject("spawn")));
        JsonObject exitData = root.has("exit") ? root.getAsJsonObject("exit")
                : (root.has("end") ? root.getAsJsonObject("end") : null);
        if (exitData != null) maze.setExit(readPoint(exitData));
        if (root.has("key")) maze.setKey(readPoint(root.getAsJsonObject("key")));
        else if (maze.getStart() != null && maze.getExit() != null) {
            List<Point> route = MazeSolver.solveBetween(maze, maze.getStart(), maze.getExit());
            if (route.size() > 2) maze.setKey(route.get(route.size() / 2));
        }
        return maze;
    }
    private static Point readPoint(JsonObject p) { return new Point(p.get("x").getAsInt(), p.get("y").getAsInt()); }

    public static int saveNew(Maze maze) throws IOException {
        int id = listMazeIds().stream().mapToInt(Integer::intValue).max().orElse(0) + 1;
        write(id, maze);
        return id;
    }
    public static void update(int id, Maze maze) throws IOException { write(id, maze); }
    private static void write(int id, Maze maze) throws IOException {
        if (maze.getStart() == null) throw new IOException("Maze must have a player spawn point.");
        if (maze.getKey() == null) throw new IOException("Maze must have a key location.");
        if (maze.getExit() == null) throw new IOException("Maze must have an exit location.");
        if (MazeSolver.solveBetween(maze, maze.getStart(), maze.getKey()).isEmpty()
                || MazeSolver.solveBetween(maze, maze.getKey(), maze.getExit()).isEmpty()) {
            throw new IOException("The key and exit must be reachable from the player spawn.");
        }
        Files.createDirectories(DIRECTORY);
        JsonObject root = new JsonObject();
        root.addProperty("LevelID", id);
        JsonObject size = new JsonObject(); size.addProperty("width", maze.getWidth()); size.addProperty("height", maze.getHeight()); root.add("size", size);
        JsonArray rows = new JsonArray();
        for (int y=0; y<maze.getHeight(); y++) { JsonArray row = new JsonArray(); for (int x=0; x<maze.getWidth(); x++) row.add(maze.getCell(x,y)); rows.add(row); }
        root.add("tiles", rows);
        JsonObject player = new JsonObject(); JsonObject spawn = new JsonObject(); spawn.addProperty("x", maze.getStart().x); spawn.addProperty("y", maze.getStart().y); player.add("spawn", spawn); root.add("player", player);
        JsonObject key = new JsonObject(); key.addProperty("x", maze.getKey().x); key.addProperty("y", maze.getKey().y); root.add("key", key);
        JsonObject exit = new JsonObject(); exit.addProperty("x", maze.getExit().x); exit.addProperty("y", maze.getExit().y); root.add("exit", exit);
        Files.writeString(getPath(id), GSON.toJson(root), StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }
    public static void delete(int id) throws IOException { Files.deleteIfExists(getPath(id)); }
}
