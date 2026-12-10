package Game.Maze.Model;

import java.awt.Point;

/** Grid model with spawn, key, and exit markers. */
public class Maze {
    public static final int FLOOR = 0;
    public static final int WALL = 2;

    private final int width;
    private final int height;
    private final int[][] cells;
    private Point start;
    private Point key;
    private Point end;

    public Maze(int width, int height) {
        if (width < 3 || height < 3) throw new IllegalArgumentException("Maze dimensions must be at least 3x3.");
        this.width = width;
        this.height = height;
        this.cells = new int[height][width];
        for (int x = 0; x < width; x++) { cells[0][x] = WALL; cells[height - 1][x] = WALL; }
        for (int y = 0; y < height; y++) { cells[y][0] = WALL; cells[y][width - 1] = WALL; }
    }

    private Maze(Maze source) {
        this.width = source.width;
        this.height = source.height;
        this.cells = source.copyCells();
        this.start = copyPoint(source.start);
        this.key = copyPoint(source.key);
        this.end = copyPoint(source.end);
    }

    private static Point copyPoint(Point point) { return point == null ? null : new Point(point); }

    public Maze copy() { return new Maze(this); }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getCell(int x, int y) { return cells[y][x]; }
    public boolean isBoundary(int x, int y) { return x == 0 || y == 0 || x == width - 1 || y == height - 1; }

    public void setCell(int x, int y, int value) {
        if (!inBounds(x, y) || isBoundary(x, y) || isMarker(x, y)) return;
        cells[y][x] = value == WALL ? WALL : FLOOR;
    }

    private boolean inBounds(int x, int y) { return x >= 0 && y >= 0 && x < width && y < height; }
    private boolean isMarker(int x, int y) {
        return isAt(start, x, y) || isAt(key, x, y) || isAt(end, x, y);
    }
    private boolean isAt(Point point, int x, int y) { return point != null && point.x == x && point.y == y; }

    public int[][] copyCells() {
        int[][] copy = new int[height][width];
        for (int y = 0; y < height; y++) copy[y] = cells[y].clone();
        return copy;
    }

    public void restoreCells(int[][] source) {
        for (int y = 0; y < height; y++) System.arraycopy(source[y], 0, cells[y], 0, width);
        enforceBoundary();
    }

    private void enforceBoundary() {
        for (int x = 0; x < width; x++) { cells[0][x] = WALL; cells[height - 1][x] = WALL; }
        for (int y = 0; y < height; y++) { cells[y][0] = WALL; cells[y][width - 1] = WALL; }
        setMarkerFloor(start);
        setMarkerFloor(key);
        setMarkerFloor(end);
    }

    private void setMarkerFloor(Point point) {
        if (point != null && inBounds(point.x, point.y)) cells[point.y][point.x] = FLOOR;
    }

    public Point getStart() { return copyPoint(start); }
    public Point getKey() { return copyPoint(key); }
    public Point getEnd() { return copyPoint(end); }
    public Point getExit() { return getEnd(); }

    public boolean setStart(Point point) {
        if (point != null && (!inBounds(point.x, point.y) || !isBoundary(point.x, point.y)
                || point.equals(end) || point.equals(key))) return false;
        clearMarkerCell(start);
        start = copyPoint(point);
        setMarkerFloor(start);
        return true;
    }

    public boolean setKey(Point point) {
        if (point != null && (!inBounds(point.x, point.y) || isBoundary(point.x, point.y)
                || point.equals(start) || point.equals(end))) return false;
        clearMarkerCell(key);
        key = copyPoint(point);
        setMarkerFloor(key);
        return true;
    }

    /** The exit may be placed on any walkable grid cell, including an interior cell. */
    public boolean setEnd(Point point) {
        if (point != null && (!inBounds(point.x, point.y) || point.equals(start) || point.equals(key))) return false;
        clearMarkerCell(end);
        end = copyPoint(point);
        setMarkerFloor(end);
        return true;
    }

    public boolean setExit(Point point) { return setEnd(point); }

    private void clearMarkerCell(Point point) {
        if (point == null || !inBounds(point.x, point.y)) return;
        cells[point.y][point.x] = isBoundary(point.x, point.y) ? WALL : FLOOR;
    }
}
