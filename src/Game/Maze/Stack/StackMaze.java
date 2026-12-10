package Game.Maze.Stack;

import Game.Maze.Model.Maze;

/** Linked-node LIFO implementation for storing Maze snapshots. */
public final class StackMaze {
    private Node top;
    private int size;

    public void push(Maze maze) {
        if (maze == null) {
            throw new IllegalArgumentException("Maze cannot be null.");
        }
        top = new Node(maze, top);
        size++;
    }

    public Maze pop() {
        if (top == null) {
            return null;
        }
        Maze maze = top.getMaze();
        top = top.getNext();
        size--;
        return maze;
    }

    public Maze peek() {
        return top == null ? null : top.getMaze();
    }

    public boolean isEmpty() {
        return top == null;
    }

    public int size() {
        return size;
    }

    public void clear() {
        top = null;
        size = 0;
    }
}
