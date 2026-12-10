package Game.Maze.Stack;

import Game.Maze.Model.Maze;

/** A linked stack node containing an independent Maze snapshot. */
public final class Node {
    private final Maze maze;
    private Node next;

    Node(Maze maze, Node next) {
        this.maze = maze.copy();
        this.next = next;
    }

    /** Returns a copy so callers cannot mutate the stored snapshot. */
    public Maze getMaze() {
        return maze.copy();
    }

    public Node getNext() {
        return next;
    }

    void setNext(Node next) {
        this.next = next;
    }
}
