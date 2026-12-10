package Game.Maze.Stack;

import Game.Maze.Model.Maze;

/** Operations used by the editor to manage Maze nodes in a LIFO stack. */
public final class StackManager {
    private final Stack mazeStack = new Stack();
    public void pushMaze(Maze maze) { mazeStack.push(maze); }
    public Maze popMaze() { return mazeStack.pop(); }
    public Maze peekMaze() { return mazeStack.peek(); }
    public boolean isEmpty() { return mazeStack.isEmpty(); }
    public int size() { return mazeStack.size(); }
    public void clear() { mazeStack.clear(); }
}
