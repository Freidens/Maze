package Game.Maze.Solver;

import java.awt.Point;
import Game.Maze.Model.Maze;
import java.util.*;

/** Depth-first maze solver using a stack; returns only the final route. */
public final class MazeSolver {
    private MazeSolver() {}

    public static List<Point> solve(Maze maze) {
        Point start = maze.getStart();
        Point end = maze.getEnd();
        if (start == null || end == null) return Collections.emptyList();

        int width = maze.getWidth(), height = maze.getHeight();
        boolean[][] visited = new boolean[height][width];
        Point[][] previous = new Point[height][width];
        Deque<Point> stack = new ArrayDeque<>();
        stack.push(start);
        visited[start.y][start.x] = true;
        int[][] directions = {{0,-1},{1,0},{0,1},{-1,0}};

        while (!stack.isEmpty()) {
            Point current = stack.pop();
            if (current.equals(end)) {
                List<Point> path = new ArrayList<>();
                for (Point p = end; p != null; p = previous[p.y][p.x]) path.add(p);
                Collections.reverse(path);
                return path;
            }
            for (int[] d : directions) {
                int nx = current.x + d[0], ny = current.y + d[1];
                if (nx < 0 || ny < 0 || nx >= width || ny >= height
                        || visited[ny][nx] || maze.getCell(nx, ny) == Maze.WALL) continue;
                visited[ny][nx] = true;
                previous[ny][nx] = current;
                stack.push(new Point(nx, ny));
            }
        }
        return Collections.emptyList();
    }
}
