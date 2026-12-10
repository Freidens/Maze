package Game.Maze.Solver;

import Game.Maze.Model.Maze;
import java.awt.Point;
import java.util.*;

/** Breadth-first path finder for walkable maze cells. */
public final class MazeSolver {
    private MazeSolver() {}

    public static List<Point> solve(Maze maze) {
        return solveBetween(maze, maze.getStart(), maze.getExit());
    }

    public static List<Point> solveBetween(Maze maze, Point start, Point end) {
        if (maze == null || start == null || end == null) return Collections.emptyList();
        int width = maze.getWidth(), height = maze.getHeight();
        if (!inBounds(start, width, height) || !inBounds(end, width, height)) return Collections.emptyList();

        boolean[][] visited = new boolean[height][width];
        Point[][] previous = new Point[height][width];
        Deque<Point> queue = new ArrayDeque<>();
        queue.add(start);
        visited[start.y][start.x] = true;
        int[][] directions = {{0,-1},{1,0},{0,1},{-1,0}};

        while (!queue.isEmpty()) {
            Point current = queue.removeFirst();
            if (current.equals(end)) {
                List<Point> path = new ArrayList<>();
                for (Point p = end; p != null; p = previous[p.y][p.x]) path.add(p);
                Collections.reverse(path);
                return path;
            }
            for (int[] direction : directions) {
                int nx = current.x + direction[0], ny = current.y + direction[1];
                if (nx < 0 || ny < 0 || nx >= width || ny >= height
                        || visited[ny][nx] || maze.getCell(nx, ny) == Maze.WALL) continue;
                visited[ny][nx] = true;
                previous[ny][nx] = current;
                queue.addLast(new Point(nx, ny));
            }
        }
        return Collections.emptyList();
    }

    private static boolean inBounds(Point point, int width, int height) {
        return point.x >= 0 && point.y >= 0 && point.x < width && point.y < height;
    }
}
