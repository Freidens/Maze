package Game.Maze;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class MazeEditorPanel extends JPanel {
    private enum Tool { WALL, FLOOR, START, END, ERASER }
    private final Runnable backAction;
    private Maze maze;
    private Tool selectedTool = Tool.WALL;
    private final GridCanvas gridCanvas = new GridCanvas();
    private final JComboBox<Integer> widthChoice = new JComboBox<>(new Integer[]{16,32,64,128});
    private final JComboBox<Integer> heightChoice = new JComboBox<>(new Integer[]{16,32,64,128});
    private final Deque<Snapshot> undo = new ArrayDeque<>();
    private final Deque<Snapshot> redo = new ArrayDeque<>();
    private List<Point> solution = Collections.emptyList();

    public MazeEditorPanel(Runnable backAction) {
        this.backAction = backAction;
        setLayout(new BorderLayout(12, 12));
        setBackground(new Color(27, 18, 13));
        setBorder(new EmptyBorder(16, 20, 16, 20));
        maze = new Maze(16, 16);
        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JButton back = button("BACK");
        back.addActionListener(e -> backAction.run());
        JLabel title = new JLabel("CUSTOM MAZE BUILDER", SwingConstants.CENTER);
        title.setForeground(new Color(242, 190, 103));
        title.setFont(new Font("Serif", Font.BOLD, 28));
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(new JLabel("Width")); right.add(widthChoice);
        right.add(new JLabel("Height")); right.add(heightChoice);
        styleLabelChildren(right);
        JButton newMaze = button("NEW GRID");
        newMaze.addActionListener(e -> resizeMaze());
        right.add(newMaze);
        header.add(back, BorderLayout.WEST);
        header.add(title, BorderLayout.CENTER);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JComponent buildCenter() {
        JPanel center = new JPanel(new BorderLayout(12, 0));
        center.setOpaque(false);
        JPanel tools = new JPanel();
        tools.setLayout(new BoxLayout(tools, BoxLayout.Y_AXIS));
        tools.setBackground(new Color(54, 34, 23));
        tools.setBorder(new EmptyBorder(12, 10, 12, 10));
        tools.setPreferredSize(new Dimension(150, 10));
        tools.add(toolButton("WALL", Tool.WALL));
        tools.add(Box.createVerticalStrut(8));
        tools.add(toolButton("FLOOR", Tool.FLOOR));
        tools.add(Box.createVerticalStrut(8));
        tools.add(toolButton("START", Tool.START));
        tools.add(Box.createVerticalStrut(8));
        tools.add(toolButton("END", Tool.END));
        tools.add(Box.createVerticalStrut(8));
        tools.add(toolButton("ERASER", Tool.ERASER));
        JScrollPane scroll = new JScrollPane(gridCanvas);
        scroll.getViewport().setBackground(new Color(18, 13, 10));
        scroll.setBorder(BorderFactory.createLineBorder(new Color(166, 103, 48), 2));
        center.add(tools, BorderLayout.WEST);
        center.add(scroll, BorderLayout.CENTER);
        return center;
    }

    private JComponent buildFooter() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        footer.setOpaque(false);
        JButton undoButton = button("UNDO"); undoButton.addActionListener(e -> undo());
        JButton redoButton = button("REDO"); redoButton.addActionListener(e -> redo());
        JButton solve = button("SHOW SOLUTION"); solve.addActionListener(e -> showSolution());
        JButton clear = button("CLEAR PATH"); clear.addActionListener(e -> { solution = Collections.emptyList(); gridCanvas.repaint(); });
        JButton save = button("SAVE MAZE"); save.addActionListener(e -> saveMaze());
        footer.add(undoButton); footer.add(redoButton); footer.add(solve); footer.add(clear); footer.add(save);
        return footer;
    }

    private JButton toolButton(String label, Tool tool) {
        JButton b = button(label);
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.addActionListener(e -> selectedTool = tool);
        return b;
    }

    private JButton button(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setForeground(new Color(255, 224, 166));
        b.setBackground(new Color(105, 57, 30));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(196, 126, 57), 2),
                new EmptyBorder(8, 12, 8, 12)));
        return b;
    }

    private void styleLabelChildren(Container container) {
        for (Component c : container.getComponents()) if (c instanceof JLabel label) {
            label.setForeground(new Color(255, 220, 165));
        }
    }

    private void resizeMaze() {
        int width = (Integer) widthChoice.getSelectedItem();
        int height = (Integer) heightChoice.getSelectedItem();
        if (maze.getWidth() != width || maze.getHeight() != height) {
            if (JOptionPane.showConfirmDialog(this, "Changing dimensions clears the current maze. Continue?",
                    "New maze", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            maze = new Maze(width, height);
            undo.clear(); redo.clear(); solution = Collections.emptyList();
            gridCanvas.revalidate(); gridCanvas.repaint();
        }
    }

    private void recordUndo() {
        undo.push(new Snapshot(maze.copyCells(), maze.getStart(), maze.getEnd()));
        redo.clear();
    }

    private void undo() {
        if (undo.isEmpty()) return;
        redo.push(snapshot()); restore(undo.pop());
    }
    private void redo() {
        if (redo.isEmpty()) return;
        undo.push(snapshot()); restore(redo.pop());
    }
    private Snapshot snapshot() { return new Snapshot(maze.copyCells(), maze.getStart(), maze.getEnd()); }
    private void restore(Snapshot s) { maze.restoreCells(s.cells); maze.setStart(s.start); maze.setEnd(s.end); solution = Collections.emptyList(); gridCanvas.repaint(); }

    private void editCell(int x, int y) {
        if (x < 0 || y < 0 || x >= maze.getWidth() || y >= maze.getHeight()) return;
        recordUndo();
        Point cell = new Point(x, y);
        switch (selectedTool) {
            case WALL -> { if (!cell.equals(maze.getStart()) && !cell.equals(maze.getEnd())) maze.setCell(x, y, Maze.WALL); }
            case FLOOR -> maze.setCell(x, y, Maze.FLOOR);
            case START -> { maze.setStart(cell); maze.setCell(x, y, Maze.FLOOR); }
            case END -> { maze.setEnd(cell); maze.setCell(x, y, Maze.FLOOR); }
            case ERASER -> { maze.setCell(x, y, Maze.FLOOR); if (cell.equals(maze.getStart())) maze.setStart(null); if (cell.equals(maze.getEnd())) maze.setEnd(null); }
        }
        solution = Collections.emptyList(); gridCanvas.repaint();
    }

    private void showSolution() {
        if (maze.getStart() == null || maze.getEnd() == null) {
            JOptionPane.showMessageDialog(this, "Place both a Start and an End point first."); return;
        }
        solution = MazeSolver.solve(maze);
        if (solution.isEmpty()) JOptionPane.showMessageDialog(this, "No route connects Start to End.");
        gridCanvas.repaint();
    }

    private void saveMaze() {
        if (maze.getStart() == null || maze.getEnd() == null) {
            JOptionPane.showMessageDialog(this, "Place both a Start and an End point before saving."); return;
        }
        if (MazeSolver.solve(maze).isEmpty()) {
            JOptionPane.showMessageDialog(this, "This maze has no valid route. Add or remove walls before saving."); return;
        }
        try {
            int id = MazeStorage.saveNew(maze);
            JOptionPane.showMessageDialog(this, "Maze saved as level_" + id + ".json");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not save maze: " + ex.getMessage(), "Save error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private record Snapshot(int[][] cells, Point start, Point end) {}

    private class GridCanvas extends JPanel {
        private static final int CELL = 28;
        GridCanvas() {
            setBackground(new Color(18, 13, 10));
            addMouseListener(new MouseAdapter() { @Override public void mousePressed(MouseEvent e) { paintCell(e); } });
            addMouseMotionListener(new MouseAdapter() { @Override public void mouseDragged(MouseEvent e) { paintCell(e); } });
        }
        private void paintCell(MouseEvent e) {
            int x = e.getX() / CELL, y = e.getY() / CELL;
            editCell(x, y);
        }
        @Override public Dimension getPreferredSize() { return new Dimension(maze.getWidth()*CELL+1, maze.getHeight()*CELL+1); }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            Set<Point> path = new HashSet<>(solution);
            for (int y=0; y<maze.getHeight(); y++) for (int x=0; x<maze.getWidth(); x++) {
                int px=x*CELL, py=y*CELL;
                Color color = maze.getCell(x,y)==Maze.WALL ? new Color(91,54,34) : new Color(177,133,82);
                if (path.contains(new Point(x,y))) color = new Color(91,190,104);
                g.setColor(color); g.fillRect(px+1,py+1,CELL-2,CELL-2);
                g.setColor(new Color(45,31,23)); g.drawRect(px,py,CELL,CELL);
            }
            drawMarker(g, maze.getStart(), new Color(70,170,245), "S");
            drawMarker(g, maze.getEnd(), new Color(225,76,60), "E");
            g.dispose();
        }
        private void drawMarker(Graphics2D g, Point p, Color color, String label) {
            if (p == null) return;
            g.setColor(color); g.fillRect(p.x*CELL+2,p.y*CELL+2,CELL-4,CELL-4);
            g.setColor(Color.WHITE); g.setFont(new Font("SansSerif",Font.BOLD,14));
            g.drawString(label,p.x*CELL+9,p.y*CELL+19);
        }
    }
}
