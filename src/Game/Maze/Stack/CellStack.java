package Game.Maze.Stack;

/**
 * Linked-node LIFO stack for maze-generation grid coordinates.
 * Kept separate from Stack, which stores Maze snapshots for editor undo/redo.
 */
public final class CellStack {
    private Node top;
    private int size;

    public void push(int x, int y) {
        top = new Node(x, y, top);
        size++;
    }

    public Cell pop() {
        if (top == null) return null;
        Cell cell = new Cell(top.x, top.y);
        top = top.next;
        size--;
        return cell;
    }

    public boolean isEmpty() { return top == null; }
    public int size() { return size; }

    public record Cell(int x, int y) {}

    private static final class Node {
        private final int x, y;
        private final Node next;
        private Node(int x, int y, Node next) {
            this.x = x;
            this.y = y;
            this.next = next;
        }
    }
}
