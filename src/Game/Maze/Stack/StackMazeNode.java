package Game.Maze.Stack;

import Game.Maze.Model.Maze;

/** One linked-list node in the custom maze stack. */
public final class StackMazeNode {
    private final Maze maze;
    private StackMazeNode next;

    StackMazeNode(Maze maze, StackMazeNode next) { this.maze = maze; this.next = next; }
    public Maze getMaze() { return maze.copy(); }
    public StackMazeNode getNext() { return next; }
    void setNext(StackMazeNode next) { this.next = next; }
}
