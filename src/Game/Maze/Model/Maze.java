package Game.Maze.Model;

import java.awt.Point;

/** Grid model. The outer ring is always a wall except where Start/End are placed. */
public class Maze {
    public static final int FLOOR = 0;
    public static final int WALL = 2;

    private final int width;
    private final int height;
    private final int[][] cells;
    private Point start;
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
        this.width = source.width; this.height = source.height;
        this.cells = source.copyCells();
        this.start = source.getStart(); this.end = source.getEnd();
    }

    public Maze copy() { return new Maze(this); }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getCell(int x, int y) { return cells[y][x]; }
    public boolean isBoundary(int x, int y) { return x == 0 || y == 0 || x == width - 1 || y == height - 1; }
    public void setCell(int x, int y, int value) {
        if (!inBounds(x,y) || isBoundary(x,y) || isMarker(x,y)) return;
        cells[y][x] = value == WALL ? WALL : FLOOR;
    }
    private boolean inBounds(int x,int y) { return x >= 0 && y >= 0 && x < width && y < height; }
    private boolean isMarker(int x,int y) { return (start != null && start.x == x && start.y == y) || (end != null && end.x == x && end.y == y); }
    public int[][] copyCells() { int[][] copy = new int[height][width]; for (int y=0;y<height;y++) copy[y]=cells[y].clone(); return copy; }
    public void restoreCells(int[][] source) { for (int y=0;y<height;y++) System.arraycopy(source[y],0,cells[y],0,width); enforceBoundary(); }
    private void enforceBoundary() {
        for (int x=0;x<width;x++) { cells[0][x]=WALL; cells[height-1][x]=WALL; }
        for (int y=0;y<height;y++) { cells[y][0]=WALL; cells[y][width-1]=WALL; }
        if (start != null) cells[start.y][start.x]=FLOOR;
        if (end != null) cells[end.y][end.x]=FLOOR;
    }
    public Point getStart() { return start == null ? null : new Point(start); }
    public Point getEnd() { return end == null ? null : new Point(end); }
    public boolean setStart(Point point) { if (point != null && (!inBounds(point.x,point.y) || !isBoundary(point.x,point.y) || point.equals(end))) return false; if (start != null) cells[start.y][start.x]=WALL; start=point==null?null:new Point(point); if(start!=null) cells[start.y][start.x]=FLOOR; return true; }
    public boolean setEnd(Point point) { if (point != null && (!inBounds(point.x,point.y) || !isBoundary(point.x,point.y) || point.equals(start))) return false; if (end != null) cells[end.y][end.x]=WALL; end=point==null?null:new Point(point); if(end!=null) cells[end.y][end.x]=FLOOR; return true; }
}
