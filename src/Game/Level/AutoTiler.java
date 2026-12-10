package Game.Level;

import java.util.*;

/** Builds a visual sprite map from a logical terrain map (0 = floor, 2 = wall). */
public final class AutoTiler {
    private static final int FLOOR = 0, WALL = 2;
    private static final int N = 0, S = 1, W = 2, E = 3;
    private static final int[] DX = {0, 0, -1, 1};
    private static final int[] DY = {-1, 1, 0, 0};
    private static final int[] OPPOSITE = {S, N, E, W};
    private static final int[] WALL_SPRITES = {20,21,22,23,24,25,26,27,28,29,30,31,32,33,34};
    private static final Map<Integer, Rule> RULES = createRules();

    private AutoTiler() { }

    public record Result(double[][] spriteMap, boolean[][] invalid) { }

    public static Result generate(double[][] terrain) {
        validate(terrain);
        int h = terrain.length, w = terrain[0].length;
        double[][] sprites = new double[h][w];
        boolean[][] invalid = new boolean[h][w];
        boolean[][] visited = new boolean[h][w];

        // Floor sprites are selected directly from their four neighboring terrain cells.
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (terrain[y][x] == FLOOR) sprites[y][x] = floorSprite(terrain, x, y) / 10.0;
            }
        }

        // Solve each connected group of wall cells independently.
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (terrain[y][x] != WALL || visited[y][x]) continue;
                List<Cell> component = collectWallComponent(terrain, x, y, visited);
                Map<Cell, Integer> solution = solveComponent(terrain, component);
                if (solution == null) {
                    // Show best-effort sprites, then mark only cells involved in invalid edges.
                    Map<Cell, Integer> fallback = fallbackSprites(terrain, component, invalid);
                    for (Map.Entry<Cell, Integer> entry : fallback.entrySet()) {
                        Cell cell = entry.getKey();
                        sprites[cell.y][cell.x] = entry.getValue() / 10.0;
                    }
                    markBrokenConnections(terrain, component, fallback, invalid);
                } else {
                    for (Map.Entry<Cell, Integer> entry : solution.entrySet()) {
                        Cell cell = entry.getKey();
                        sprites[cell.y][cell.x] = entry.getValue() / 10.0;
                    }
                }
            }
        }
        return new Result(sprites, invalid);
    }

    private static List<Cell> collectWallComponent(double[][] map, int startX, int startY, boolean[][] visited) {
        List<Cell> cells = new ArrayList<>();
        ArrayDeque<Cell> queue = new ArrayDeque<>();
        queue.add(new Cell(startX, startY));
        visited[startY][startX] = true;
        while (!queue.isEmpty()) {
            Cell cell = queue.removeFirst();
            cells.add(cell);
            for (int d = 0; d < 4; d++) {
                int nx = cell.x + DX[d], ny = cell.y + DY[d];
                if (isWall(map, nx, ny) && !visited[ny][nx]) {
                    visited[ny][nx] = true;
                    queue.addLast(new Cell(nx, ny));
                }
            }
        }
        return cells;
    }

    private static Map<Cell, Integer> solveComponent(double[][] map, List<Cell> cells) {
        Map<Cell, Set<Integer>> domains = new LinkedHashMap<>();
        for (Cell cell : cells) {
            Set<Integer> domain = new LinkedHashSet<>();
            for (int sprite : WALL_SPRITES) {
                if (fitsTerrain(map, cell, sprite)) domain.add(sprite);
            }
            if (domain.isEmpty()) return null;
            domains.put(cell, domain);
        }
        return search(map, domains);
    }

    private static Map<Cell, Integer> search(double[][] map, Map<Cell, Set<Integer>> domains) {
        if (!propagate(map, domains)) return null;
        Cell next = null;
        int smallest = Integer.MAX_VALUE;
        for (Map.Entry<Cell, Set<Integer>> entry : domains.entrySet()) {
            int count = entry.getValue().size();
            if (count > 1 && count < smallest) {
                smallest = count;
                next = entry.getKey();
            }
        }
        if (next == null) {
            Map<Cell, Integer> result = new LinkedHashMap<>();
            for (Map.Entry<Cell, Set<Integer>> entry : domains.entrySet()) {
                result.put(entry.getKey(), entry.getValue().iterator().next());
            }
            return result;
        }
        for (int candidate : domains.get(next)) {
            Map<Cell, Set<Integer>> branch = copy(domains);
            branch.get(next).clear();
            branch.get(next).add(candidate);
            Map<Cell, Integer> result = search(map, branch);
            if (result != null) return result;
        }
        return null;
    }

    private static boolean propagate(double[][] map, Map<Cell, Set<Integer>> domains) {
        boolean changed;
        do {
            changed = false;
            for (Map.Entry<Cell, Set<Integer>> entry : domains.entrySet()) {
                Cell cell = entry.getKey();
                for (int d = 0; d < 4; d++) {
                    int nx = cell.x + DX[d], ny = cell.y + DY[d];
                    if (!isWall(map, nx, ny)) continue;
                    Cell neighbor = new Cell(nx, ny);
                    Set<Integer> neighborDomain = domains.get(neighbor);
                    if (neighborDomain == null) continue;
                    Iterator<Integer> it = entry.getValue().iterator();
                    while (it.hasNext()) {
                        int currentSprite = it.next();
                        boolean supported = false;
                        for (int neighborSprite : neighborDomain) {
                            if (compatible(currentSprite, neighborSprite, d)) {
                                supported = true;
                                break;
                            }
                        }
                        if (!supported) {
                            it.remove();
                            changed = true;
                        }
                    }
                    if (entry.getValue().isEmpty()) return false;
                }
            }
        } while (changed);
        return true;
    }


    private static Map<Cell, Integer> fallbackSprites(double[][] map, List<Cell> cells, boolean[][] invalid) {
        Map<Cell, Integer> chosen = new LinkedHashMap<>();
        for (Cell cell : cells) {
            for (int sprite : WALL_SPRITES) {
                if (fitsTerrain(map, cell, sprite)) {
                    chosen.put(cell, sprite);
                    break;
                }
            }
            if (!chosen.containsKey(cell)) invalid[cell.y][cell.x] = true;
        }
        return chosen;
    }

    private static void markBrokenConnections(double[][] map, List<Cell> cells,
                                              Map<Cell, Integer> chosen, boolean[][] invalid) {
        for (Cell cell : cells) {
            Integer sprite = chosen.get(cell);
            if (sprite == null) continue;
            for (int d = 0; d < 4; d++) {
                int nx = cell.x + DX[d], ny = cell.y + DY[d];
                if (!isWall(map, nx, ny)) continue;
                Integer neighborSprite = chosen.get(new Cell(nx, ny));
                if (neighborSprite == null || !compatible(sprite, neighborSprite, d)) {
                    invalid[cell.y][cell.x] = true;
                    if (neighborSprite != null) invalid[ny][nx] = true;
                }
            }
        }
    }

    private static boolean fitsTerrain(double[][] map, Cell cell, int sprite) {
        Rule rule = RULES.get(sprite);
        for (int d = 0; d < 4; d++) {
            boolean wall = isWall(map, cell.x + DX[d], cell.y + DY[d]);
            if (wall && rule.allowedWalls[d].isEmpty()) return false;
            if (!wall && !rule.allowsFloor[d]) return false;
        }
        return true;
    }

    private static boolean compatible(int a, int b, int direction) {
        // Purple wall sprites 40-54 are visual counterparts of 20-34.
        // Normalize them before checking the original reciprocal connection rules.
        int baseA = originalCounterpart(a);
        int baseB = originalCounterpart(b);
        return RULES.get(baseA).allowedWalls[direction].contains(baseB)
                && RULES.get(baseB).allowedWalls[OPPOSITE[direction]].contains(baseA);
    }

    private static int originalCounterpart(int spriteId) {
        return spriteId >= 40 && spriteId <= 54 ? spriteId - 20 : spriteId;
    }

    /** Returns the purple visual counterpart while retaining the original wall's tiling rules. */
    public static int purpleCounterpart(int spriteId) {
        if (spriteId < 20 || spriteId > 34) {
            throw new IllegalArgumentException("No purple counterpart for wall sprite: " + spriteId);
        }
        return spriteId + 20;
    }

    private static Map<Cell, Set<Integer>> copy(Map<Cell, Set<Integer>> source) {
        Map<Cell, Set<Integer>> result = new LinkedHashMap<>();
        source.forEach((cell, values) -> result.put(cell, new LinkedHashSet<>(values)));
        return result;
    }

    private static int floorSprite(double[][] map, int x, int y) {
        boolean[] actual = {
                !isWall(map, x, y - 1), !isWall(map, x, y + 1),
                !isWall(map, x - 1, y), !isWall(map, x + 1, y)
        };
        boolean[][] patterns = {
                {true,true,false,false}, {false,false,true,true}, {true,true,true,true},
                {true,false,true,false}, {false,true,true,false}, {true,false,false,true},
                {false,true,false,true}, {false,true,false,false}, {true,false,false,false},
                {false,false,true,false}, {false,false,false,true}, {true,true,false,true},
                {true,true,true,false}, {true,false,true,true}, {false,true,true,true},
                // Isolated floor: walls on all four sides. This can occur in
                // imported mazes even when the maze's main route is solvable.
                {false,false,false,false}
        };
        for (int i = 0; i < patterns.length; i++) if (Arrays.equals(actual, patterns[i])) return i;
        throw new IllegalStateException("No floor sprite matches terrain cell (" + x + ", " + y + ").");
    }

    private static boolean isWall(double[][] map, int x, int y) {
        return y >= 0 && y < map.length && x >= 0 && x < map[0].length && map[y][x] == WALL;
    }

    private static void validate(double[][] map) {
        if (map == null || map.length == 0 || map[0] == null || map[0].length == 0)
            throw new IllegalArgumentException("Terrain map cannot be empty.");
        int width = map[0].length;
        for (int y = 0; y < map.length; y++) {
            if (map[y] == null || map[y].length != width) throw new IllegalArgumentException("Terrain map must be rectangular.");
            for (int x = 0; x < width; x++) {
                if (map[y][x] != FLOOR && map[y][x] != WALL)
                    throw new IllegalArgumentException("Unknown terrain value at (" + x + ", " + y + "): " + map[y][x]);
            }
        }
    }

    private static Map<Integer, Rule> createRules() {
        Map<Integer, Rule> r = new HashMap<>();
        add(r,20,null,null,list(20,21,23,26,28,30,33),list(20,22,24,26,28,29,31,33));
        add(r,21,null,null,null,list(20,22,24,26,29,31,33));
        add(r,22,null,null,list(20,21,23,26,28,30,33),null);
        add(r,23,list(27,28,29,30,31,32,33),null,null,list(20,22,24,26,29,31,33));
        add(r,24,list(27,28,29,30,31,32,33),null,list(20,21,23,26,28,30,33),null);
        add(r,25,list(27,28,29,30,31,32,33),null,null,null);
        add(r,26,list(27,28,29,30,31,32,33),null,list(20,21,23,26,28,30,33),list(20,22,24,26,29,31,33));
        add(r,27,list(27,28,29,30,31,32,33),list(23,24,25,26,27,28,29),null,null);
        add(r,28,list(27,28,29,30,31,32,33),list(23,24,25,26,27,28,29),null,list(20,22,24,26,29,31,33));
        add(r,29,list(27,28,29,30,31,32,33),list(23,24,25,26,27,28,29),list(20,21,23,26,28,30,33),null);
        add(r,30,null,list(23,24,25,26,27,28,29),null,list(20,22,24,26,29,31,33));
        add(r,31,null,list(23,24,25,26,27,28,29),list(20,21,23,26,28,30,33),null);
        add(r,32,null,list(23,24,25,26,27,28,29),null,null);
        // User-approved addition: 2.8 is listed on 3.3's east side.
        // Strict reciprocal matching still rejects it because 2.8's west side is floor-only.
        add(r,33,null,list(23,24,25,26,27,28,29),list(20,21,23,26,28,30,33),list(20,22,24,26,29,31,33,28));
        // User-approved correction: 2.9 is allowed east of 2.0.
        r.get(20).allowedWalls[E].add(29);

        // Wall 3.4: its four sides connect to the exact sprites supplied by the user.
        add(r,34,
                list(27,28,29,30,31,32,33,34),
                list(23,24,25,26,27,28,29,34),
                list(20,21,23,26,28,30,33,34),
                list(20,22,24,26,29,31,33,34));

        // Enforce strict reciprocity for every connection declared by 3.4.
        // These additions are required on the neighboring sprites' opposite sides.
        for (int id : list(27,28,29,30,31,32,33)) r.get(id).allowedWalls[S].add(34);
        for (int id : list(23,24,25,26,27,28,29)) r.get(id).allowedWalls[N].add(34);
        for (int id : list(20,21,23,26,28,30,33)) r.get(id).allowedWalls[E].add(34);
        for (int id : list(20,22,24,26,29,31,33)) r.get(id).allowedWalls[W].add(34);

        return Collections.unmodifiableMap(r);
    }

    private static void add(Map<Integer, Rule> rules, int id,
                            Set<Integer> north, Set<Integer> south, Set<Integer> west, Set<Integer> east) {
        Set<Integer>[] walls = new Set[]{north == null ? new HashSet<>() : north,
                south == null ? new HashSet<>() : south, west == null ? new HashSet<>() : west,
                east == null ? new HashSet<>() : east};
        boolean[] floor = {north == null, south == null, west == null, east == null};
        rules.put(id, new Rule(walls, floor));
    }

    private static Set<Integer> list(Integer... ids) { return new HashSet<>(Arrays.asList(ids)); }
    private record Cell(int x, int y) { }
    private record Rule(Set<Integer>[] allowedWalls, boolean[] allowsFloor) { }
}