package Game.Maze.Editor;

import Game.Maze.Model.Maze;
import Game.Maze.Solver.MazeSolver;
import Game.Maze.Storage.MazeStorage;
import Game.Maze.Stack.StackManager;
import UI.Components.SmoothScroller;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class MazeEditorPanel extends JPanel {
    private enum Tool { WALL, FLOOR, START, KEY, EXIT, ERASER }
    private final Runnable backAction;
    private Maze maze;
    private Integer editingMazeId;
    private Tool selectedTool = Tool.WALL;
    private final GridCanvas gridCanvas = new GridCanvas();
    private final JComboBox<Integer> widthChoice = new JComboBox<>(new Integer[]{16,32,64,128});
    private final JComboBox<Integer> heightChoice = new JComboBox<>(new Integer[]{16,32,64,128});
    private final StackManager undo = new StackManager();
    private final StackManager redo = new StackManager();
    private Maze strokeBefore;
    private JScrollPane mazeScroll;
    private double zoom = 1.0;
    private JSlider zoomSlider;
    private SmoothScroller verticalScroller;
    private SmoothScroller horizontalScroller;
    private List<Point> solution = Collections.emptyList();
    private final java.util.Map<Tool, JButton> toolButtons = new java.util.EnumMap<>(Tool.class);

    public MazeEditorPanel(Runnable backAction) {
        this.backAction = backAction;
        setLayout(new BorderLayout(12, 12));
        setBackground(new Color(29, 21, 17));
        setBorder(new EmptyBorder(22, 28, 22, 28));
        maze = new Maze(16, 16);
        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        installKeyboardShortcuts();
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JButton back = button("BACK");
        back.addActionListener(e -> backAction.run());
        JLabel title = new JLabel("MAZE WORKSHOP", SwingConstants.CENTER);
        title.setForeground(new Color(238, 190, 112));
        title.setFont(new Font("Serif", Font.BOLD, 30));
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
        tools.setBackground(new Color(48, 35, 26));
        tools.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(105, 76, 48)), new EmptyBorder(16, 12, 16, 12)));
        tools.setPreferredSize(new Dimension(164, 10));
        tools.add(toolButton("▧   WALL", Tool.WALL));
        tools.add(Box.createVerticalStrut(8));
        tools.add(toolButton("▦   FLOOR", Tool.FLOOR));
        tools.add(Box.createVerticalStrut(8));
        tools.add(toolButton("S   START", Tool.START));
        tools.add(Box.createVerticalStrut(8));
        tools.add(toolButton("◆   KEY", Tool.KEY));
        tools.add(Box.createVerticalStrut(8));
        tools.add(toolButton("X   EXIT", Tool.EXIT));
        tools.add(Box.createVerticalStrut(8));
        tools.add(toolButton("⌫   ERASER", Tool.ERASER));
        mazeScroll = new JScrollPane(gridCanvas);
        JScrollPane scroll = mazeScroll;
        scroll.getViewport().setBackground(new Color(23, 18, 15));
        scroll.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(129, 91, 55), 2), BorderFactory.createEmptyBorder(2,2,2,2)));
        // Keep both canvas scrollbars hidden. Navigation is handled by the mouse wheel.
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        verticalScroller = new SmoothScroller(scroll.getVerticalScrollBar(), 100.0, 0.18);
        horizontalScroller = new SmoothScroller(scroll.getHorizontalScrollBar(), 100.0, 0.18);
        MouseWheelListener wheelHandler = this::handleScroll;
        scroll.addMouseWheelListener(wheelHandler);
        scroll.getViewport().addMouseWheelListener(wheelHandler);
        gridCanvas.addMouseWheelListener(wheelHandler);
        center.add(tools, BorderLayout.WEST);
        center.add(scroll, BorderLayout.CENTER);
        center.add(buildZoomControls(), BorderLayout.EAST);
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
        footer.add(undoButton); footer.add(redoButton); footer.add(solve); footer.add(clear);
        footer.add(save);
        return footer;
    }

    private JComponent buildZoomControls() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(8, 8, 8, 0));

        JLabel label = new JLabel("ZOOM", SwingConstants.CENTER);
        label.setForeground(new Color(255, 220, 165));
        label.setAlignmentX(Component.CENTER_ALIGNMENT);

        zoomSlider = new JSlider(SwingConstants.VERTICAL, 50, 300, 100);
        zoomSlider.setPreferredSize(new Dimension(48, 220));
        zoomSlider.setMaximumSize(new Dimension(48, 220));
        zoomSlider.setOpaque(false);
        zoomSlider.setMajorTickSpacing(50);
        zoomSlider.setPaintTicks(true);
        zoomSlider.setToolTipText("Zoom: 50% to 300%");
        zoomSlider.addChangeListener(e -> setZoom(zoomSlider.getValue() / 100.0, null, false));

        JLabel percentage = new JLabel("100%", SwingConstants.CENTER);
        percentage.setForeground(new Color(255, 220, 165));
        percentage.setAlignmentX(Component.CENTER_ALIGNMENT);
        zoomSlider.addChangeListener(e -> percentage.setText(zoomSlider.getValue() + "%"));

        panel.add(label);
        panel.add(Box.createVerticalStrut(8));
        panel.add(zoomSlider);
        panel.add(Box.createVerticalStrut(6));
        panel.add(percentage);
        return panel;
    }

    private JButton toolButton(String label, Tool tool) {
        JButton b = button(label);
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        toolButtons.put(tool, b);
        b.addActionListener(e -> selectTool(tool));
        refreshToolButtons();
        return b;
    }

    private JButton button(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setForeground(new Color(245, 224, 190));
        b.setBackground(new Color(77, 55, 39));
        b.setFont(new Font("SansSerif", Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(143, 101, 59), 1),
                new EmptyBorder(9, 12, 9, 12)));
        return b;
    }

    private void selectTool(Tool tool) { selectedTool = tool; refreshToolButtons(); }

    private void refreshToolButtons() {
        for (java.util.Map.Entry<Tool, JButton> entry : toolButtons.entrySet()) {
            boolean active = entry.getKey() == selectedTool;
            entry.getValue().setBackground(active ? new Color(194, 139, 78) : new Color(77, 55, 39));
            entry.getValue().setForeground(active ? new Color(38, 27, 19) : new Color(245, 224, 190));
            entry.getValue().setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(active ? new Color(255, 211, 145) : new Color(143, 101, 59), active ? 2 : 1),
                    new EmptyBorder(9, 12, 9, 12)));
        }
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
            undo.clear(); redo.clear(); strokeBefore = null; solution = Collections.emptyList();
            gridCanvas.revalidate(); gridCanvas.repaint();
        }
    }

    private void undo() {
        if (undo.isEmpty()) return;
        redo.pushMaze(maze);
        maze = undo.popMaze();
        solution = Collections.emptyList();
        gridCanvas.revalidate(); gridCanvas.repaint();
    }

    private void redo() {
        if (redo.isEmpty()) return;
        undo.pushMaze(maze);
        maze = redo.popMaze();
        solution = Collections.emptyList();
        gridCanvas.revalidate(); gridCanvas.repaint();
    }

    private void editCell(int x, int y) {
        if (x < 0 || y < 0 || x >= maze.getWidth() || y >= maze.getHeight()) return;
        Point cell = new Point(x, y);
        switch (selectedTool) {
            case WALL -> maze.setCell(x, y, Maze.WALL);
            case FLOOR, ERASER -> maze.setCell(x, y, Maze.FLOOR);
            case START -> maze.setStart(cell);
            case KEY -> maze.setKey(cell);
            case EXIT -> maze.setExit(cell);
        }
        solution = Collections.emptyList(); gridCanvas.repaint();
    }

    private void finishStroke() {
        if (strokeBefore != null && !sameMaze(strokeBefore, maze)) {
            undo.pushMaze(strokeBefore);
            redo.clear();
        }
        strokeBefore = null;
    }

    private boolean sameMaze(Maze a, Maze b) {
        if (a.getWidth()!=b.getWidth() || a.getHeight()!=b.getHeight()
                || !Objects.equals(a.getStart(), b.getStart())
                || !Objects.equals(a.getKey(), b.getKey())
                || !Objects.equals(a.getExit(), b.getExit())) return false;
        for (int y=0;y<a.getHeight();y++) for(int x=0;x<a.getWidth();x++)
            if(a.getCell(x,y)!=b.getCell(x,y)) return false;
        return true;
    }

    private void setZoom(double value, Point mouseInViewport, boolean zoomOutToCenter) {
        double nextZoom = Math.max(0.5, Math.min(3.0, value));
        if (Math.abs(nextZoom - zoom) < 0.001) return;

        JViewport viewport = mazeScroll.getViewport();
        Point oldView = viewport.getViewPosition();
        Dimension extent = viewport.getExtentSize();
        Point anchor = zoomOutToCenter || mouseInViewport == null
                ? new Point(extent.width / 2, extent.height / 2)
                : mouseInViewport;
        double oldCellSize = Math.max(8, Math.round(28 * zoom));
        double newCellSize = Math.max(8, Math.round(28 * nextZoom));
        double anchorGridX = (oldView.x + anchor.x - gridCanvas.offsetX()) / oldCellSize;
        double anchorGridY = (oldView.y + anchor.y - gridCanvas.offsetY()) / oldCellSize;

        zoom = nextZoom;
        if (zoomSlider != null && zoomSlider.getValue() != (int)Math.round(zoom * 100)) {
            zoomSlider.setValue((int)Math.round(zoom * 100));
        }
        gridCanvas.revalidate();
        gridCanvas.repaint();

        SwingUtilities.invokeLater(() -> {
            Dimension newExtent = viewport.getExtentSize();
            int x = (int)Math.round(anchorGridX * newCellSize + gridCanvas.offsetX() - anchor.x);
            int y = (int)Math.round(anchorGridY * newCellSize + gridCanvas.offsetY() - anchor.y);
            int maxX = Math.max(0, gridCanvas.getWidth() - newExtent.width);
            int maxY = Math.max(0, gridCanvas.getHeight() - newExtent.height);
            viewport.setViewPosition(new Point(Math.max(0, Math.min(x, maxX)), Math.max(0, Math.min(y, maxY))));
        });
    }

    private void setZoom(double value) {
        setZoom(value, null, true);
    }

    private void handleScroll(MouseWheelEvent e) {
        if (e.isControlDown()) {
            Point anchor = SwingUtilities.convertPoint(e.getComponent(), e.getPoint(), mazeScroll.getViewport());
            double factor = e.getPreciseWheelRotation() < 0 ? 1.1 : 1.0 / 1.1;
            setZoom(zoom * factor, anchor, e.getPreciseWheelRotation() > 0);
        } else if (e.isShiftDown()) {
            horizontalScroller.handleWheel(e);
        } else {
            verticalScroller.handleWheel(e);
        }
        e.consume();
    }

    private void installKeyboardShortcuts() {
        InputMap input = getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        ActionMap actions = getActionMap();
        input.put(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK), "maze-undo");
        input.put(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK), "maze-redo");
        actions.put("maze-undo", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { undo(); }
        });
        actions.put("maze-redo", new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { redo(); }
        });
    }

    private void showSolution() {
        if (maze.getStart() == null || maze.getKey() == null || maze.getExit() == null) {
            JOptionPane.showMessageDialog(this, "Place a Start, Key, and Exit first."); return;
        }
        List<Point> toKey = MazeSolver.solveBetween(maze, maze.getStart(), maze.getKey());
        List<Point> toExit = MazeSolver.solveBetween(maze, maze.getKey(), maze.getExit());
        solution = new ArrayList<>(toKey);
        if (!solution.isEmpty() && !toExit.isEmpty()) solution.addAll(toExit.subList(1, toExit.size()));
        if (toKey.isEmpty() || toExit.isEmpty()) JOptionPane.showMessageDialog(this, "The Key and Exit must both be reachable from Start.");
        gridCanvas.repaint();
    }

    public void loadSavedMaze(int id) throws IOException {
        maze = MazeStorage.loadMaze(id);
        editingMazeId = id;
        widthChoice.setSelectedItem(maze.getWidth());
        heightChoice.setSelectedItem(maze.getHeight());
        undo.clear(); redo.clear(); strokeBefore = null; solution = Collections.emptyList();
        gridCanvas.revalidate(); gridCanvas.repaint();
    }

    public void startNewMaze() {
        maze = new Maze(16, 16); editingMazeId = null;
        widthChoice.setSelectedItem(16); heightChoice.setSelectedItem(16);
        undo.clear(); redo.clear(); strokeBefore = null; solution = Collections.emptyList();
        gridCanvas.revalidate(); gridCanvas.repaint();
    }

    private void saveMaze() {
        if (maze.getStart() == null || maze.getKey() == null || maze.getExit() == null) {
            JOptionPane.showMessageDialog(this, "Place a Start, Key, and Exit point before saving."); return;
        }
        if (MazeSolver.solveBetween(maze, maze.getStart(), maze.getKey()).isEmpty()
                || MazeSolver.solveBetween(maze, maze.getKey(), maze.getExit()).isEmpty()) {
            JOptionPane.showMessageDialog(this, "The Key and Exit must both be reachable from Start. Add or remove walls before saving."); return;
        }
        try {
            int id;
            if (editingMazeId == null) { id = MazeStorage.saveNew(maze); editingMazeId = id; }
            else { id = editingMazeId; MazeStorage.update(id, maze); }
            JOptionPane.showMessageDialog(this, "Maze saved as level_" + id + ".json");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not save maze: " + ex.getMessage(), "Save error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private class GridCanvas extends JPanel {
        private static final int BASE_CELL = 28;
        private int cellSize() { return Math.max(8, (int)Math.round(BASE_CELL * zoom)); }
        private int offsetX() { return Math.max(0, (getWidth() - maze.getWidth()*cellSize()) / 2); }
        private int offsetY() { return Math.max(0, (getHeight() - maze.getHeight()*cellSize()) / 2); }
        GridCanvas() {
            setBackground(new Color(23, 18, 15));
            addMouseListener(new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    strokeBefore = maze.copy();
                    paintCell(e);
                }
                @Override public void mouseReleased(MouseEvent e) { finishStroke(); }
            });
            addMouseMotionListener(new MouseAdapter() {
                @Override public void mouseDragged(MouseEvent e) {
                    if (selectedTool == Tool.WALL || selectedTool == Tool.FLOOR || selectedTool == Tool.ERASER) paintCell(e);
                }
            });
        }
        private void paintCell(MouseEvent e) {
            int size = cellSize();
            int x = (e.getX()-offsetX()) / size, y = (e.getY()-offsetY()) / size;
            editCell(x, y);
        }
        @Override public Dimension getPreferredSize() {
            int size=cellSize();
            Dimension viewport = mazeScroll == null ? new Dimension(700,500) : mazeScroll.getViewport().getExtentSize();
            return new Dimension(Math.max(viewport.width, maze.getWidth()*size), Math.max(viewport.height, maze.getHeight()*size));
        }
        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            int size=cellSize(), ox=offsetX(), oy=offsetY();
            Set<Point> path = new HashSet<>(solution);
            for (int y=0; y<maze.getHeight(); y++) for (int x=0; x<maze.getWidth(); x++) {
                int px=ox+x*size, py=oy+y*size;
                boolean wall = maze.getCell(x,y)==Maze.WALL;
                Color color = wall ? new Color(91,59,40) : new Color(145,111,75);
                if (path.contains(new Point(x,y))) color = new Color(92,145,91);
                g.setColor(color); g.fillRect(px+1,py+1,size-2,size-2);
                g.setColor(wall ? new Color(119,81,53) : new Color(91,70,49)); g.drawRect(px,py,size,size);
                if (wall && size >= 18) { g.setColor(new Color(160,111,72,65)); g.drawLine(px+4,py+4,px+size-5,py+4); }
            }
            drawMarker(g, maze.getStart(), new Color(70,170,245), "S", size, ox, oy);
            drawMarker(g, maze.getKey(), new Color(245,190,45), "K", size, ox, oy);
            drawMarker(g, maze.getExit(), new Color(225,76,60), "X", size, ox, oy);
            g.dispose();
        }
        private void drawMarker(Graphics2D g, Point p, Color color, String label, int size, int ox, int oy) {
            if (p == null) return;
            int px=ox+p.x*size, py=oy+p.y*size;
            g.setColor(color); g.fillRoundRect(px+3,py+3,size-6,size-6,Math.max(6,size/3),Math.max(6,size/3));
            g.setColor(new Color(255,245,220)); g.setFont(new Font("SansSerif",Font.BOLD,Math.max(10,size/2)));
            FontMetrics fm=g.getFontMetrics(); g.drawString(label,px+(size-fm.stringWidth(label))/2,py+(size+fm.getAscent()-fm.getDescent())/2);
        }
    }

}
