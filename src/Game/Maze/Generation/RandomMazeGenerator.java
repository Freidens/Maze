package Game.Maze.Generation;

import Game.Maze.Model.Maze;
import Game.Maze.Solver.MazeSolver;
import Game.Maze.Stack.CellStack;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Generates a connected perfect maze using iterative depth-first search.
 * DFS uses a LIFO stack: it advances into an unvisited cell, then backtracks
 * by popping when the current cell has no unvisited neighbors.
 */
public final class RandomMazeGenerator {
    private static final int[] SUPPORTED_SIZES = {16, 32, 64, 128};
    private static final int[][] DIRECTIONS = {{0, -2}, {2, 0}, {0, 2}, {-2, 0}};

    private RandomMazeGenerator() {}

    public static Maze generate() {
        Random random = new Random();
        int width = SUPPORTED_SIZES[random.nextInt(SUPPORTED_SIZES.length)];
        int height = SUPPORTED_SIZES[random.nextInt(SUPPORTED_SIZES.length)];
        return generate(width, height, random);
    }

    public static Maze generate(int width, int height) {
        return generate(width, height, new Random());
    }

    private static Maze generate(int width, int height, Random random) {
        if (width < 5 || height < 5 || width > 128 || height > 128) {
            throw new IllegalArgumentException("Maze dimensions must be between 5 and 128.");
        }

        Maze maze = new Maze(width, height);

        // Begin with every interior tile blocked; the DFS carves connected paths.
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                maze.setCell(x, y, Maze.WALL);
            }
        }

        int startX = randomOdd(width, random);
        int startY = randomOdd(height, random);
        boolean[][] visited = new boolean[height][width];
        CellStack stack = new CellStack();

        maze.setCell(startX, startY, Maze.FLOOR);
        visited[startY][startX] = true;
        stack.push(startX, startY);

        while (!stack.isEmpty()) {
            CellStack.Cell current = stack.pop();
            List<int[]> neighbors = new ArrayList<>(4);

            for (int[] direction : DIRECTIONS) {
                int nx = current.x() + direction[0];
                int ny = current.y() + direction[1];
                if (nx > 0 && ny > 0 && nx < width - 1 && ny < height - 1
                        && !visited[ny][nx]) {
                    neighbors.add(new int[]{nx, ny, direction[0] / 2, direction[1] / 2});
                }
            }

            if (!neighbors.isEmpty()) {
                // Keep the current cell on the stack while exploring its branch.
                stack.push(current.x(), current.y());
                Collections.shuffle(neighbors, random);
                int[] next = neighbors.get(0);
                int nx = next[0], ny = next[1];
                maze.setCell(current.x() + next[2], current.y() + next[3], Maze.FLOOR);
                maze.setCell(nx, ny, Maze.FLOOR);
                visited[ny][nx] = true;
                stack.push(nx, ny);
            }
        }

        // Open a single entrance on the top boundary. Corners remain walls.
        int entranceX = startX;
        Point start = new Point(entranceX, 0);
        maze.setStart(start); // Opens the entrance while preserving the corner walls.

        // Pick a key far from the entrance and an exit far from the key.
        List<Point> fromStart = MazeSolver.solveBetween(maze, start, new Point(startX, startY));
        if (fromStart.isEmpty()) {
            throw new IllegalStateException("Generated maze has no entrance path.");
        }
        Point key = fromStart.get(Math.max(1, fromStart.size() / 2));
        Point exit = farthestReachableCell(maze, key, start);

        if (key.equals(start) || key.equals(exit) || exit.equals(start)) {
            throw new IllegalStateException("Could not place distinct maze objectives.");
        }

        maze.setKey(key);
        maze.setExit(exit);

        validate(maze);
        return maze;
    }

    private static int randomOdd(int dimension, Random random) {
        int maxOdd = dimension - 2;
        int count = (maxOdd + 1) / 2;
        return 1 + 2 * random.nextInt(count);
    }

    private static Point farthestReachableCell(Maze maze, Point origin, Point excluded) {
        Point farthest = origin;
        int width = maze.getWidth(), height = maze.getHeight();
        int[][] distance = new int[height][width];
        for (int y = 0; y < height; y++) java.util.Arrays.fill(distance[y], -1);

        java.util.ArrayDeque<Point> queue = new java.util.ArrayDeque<>();
        queue.add(origin);
        distance[origin.y][origin.x] = 0;
        int[][] dirs = {{0,-1},{1,0},{0,1},{-1,0}};
        while (!queue.isEmpty()) {
            Point current = queue.removeFirst();
            if (!current.equals(excluded)
                    && distance[current.y][current.x] > distance[farthest.y][farthest.x]) {
                farthest = current;
            }
            for (int[] dir : dirs) {
                int x = current.x + dir[0], y = current.y + dir[1];
                if (x < 0 || y < 0 || x >= width || y >= height
                        || distance[y][x] >= 0 || maze.getCell(x, y) == Maze.WALL) continue;
                distance[y][x] = distance[current.y][current.x] + 1;
                queue.addLast(new Point(x, y));
            }
        }
        return farthest;
    }

    public static void validate(Maze maze) {
        if (maze == null || maze.getWidth() < 5 || maze.getHeight() < 5
                || maze.getWidth() > 128 || maze.getHeight() > 128) {
            throw new IllegalStateException("Invalid maze dimensions.");
        }
        if (maze.getCell(0, 0) != Maze.WALL
                || maze.getCell(maze.getWidth() - 1, 0) != Maze.WALL
                || maze.getCell(0, maze.getHeight() - 1) != Maze.WALL
                || maze.getCell(maze.getWidth() - 1, maze.getHeight() - 1) != Maze.WALL) {
            throw new IllegalStateException("All four map corners must be walls.");
        }
        Point start = maze.getStart(), key = maze.getKey(), exit = maze.getExit();
        if (start == null || key == null || exit == null
                || start.equals(key) || start.equals(exit) || key.equals(exit)) {
            throw new IllegalStateException("Maze must have distinct start, key, and exit points.");
        }
        if (maze.getCell(start.x, start.y) == Maze.WALL
                || maze.getCell(key.x, key.y) == Maze.WALL
                || maze.getCell(exit.x, exit.y) == Maze.WALL
                || MazeSolver.solveBetween(maze, start, key).isEmpty()
                || MazeSolver.solveBetween(maze, key, exit).isEmpty()) {
            throw new IllegalStateException("Generated maze is not solvable.");
        }
    }
}
