package Game.Maze;

import java.awt.Point;

public class Maze {
    public static final int FLOOR = 0;
    public static final int WALL = 2;

    private final int width;
    private final int height;
    private final int[][] cells;
    private Point start;
    private Point end;

    public Maze(int width, int height) {
        this.width = width;
        this.height = height;
        this.cells = new int[height][width];
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getCell(int x, int y) { return cells[y][x]; }
    public void setCell(int x, int y, int value) { cells[y][x] = value; }
    public int[][] copyCells() {
        int[][] copy = new int[height][width];
        for (int y = 0; y < height; y++) copy[y] = cells[y].clone();
        return copy;
    }
    public void restoreCells(int[][] source) {
        for (int y = 0; y < height; y++) System.arraycopy(source[y], 0, cells[y], 0, width);
    }
    public Point getStart() { return start == null ? null : new Point(start); }
    public Point getEnd() { return end == null ? null : new Point(end); }
    public void setStart(Point point) { start = point == null ? null : new Point(point); }
    public void setEnd(Point point) { end = point == null ? null : new Point(point); }
}
