package Game.Maze.Stack;

import Game.Maze.Model.Maze;

/** Maze stack manager used by the editor's undo and redo operations. */
public final class Stack {
    private final StackMaze stackMaze = new StackMaze();

    public void push(Maze maze) {
        stackMaze.push(maze);
    }

    public Maze pop() {
        return stackMaze.pop();
    }

    public Maze peek() {
        return stackMaze.peek();
    }

    public boolean isEmpty() {
        return stackMaze.isEmpty();
    }

    public int size() {
        return stackMaze.size();
    }

    public void clear() {
        stackMaze.clear();
    }
}
