
package Game.Screen;

import Game.Engine.Inputs.KeyboardInput;
import Game.Level.Level;
import Game.Maze.Model.Maze;
import Utilities.GameConfig;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

public class GamePanel extends JPanel {

    private final GameConfig config = GameConfig.get();

    private final BufferedImage framebuffer;

    private volatile Level level;
    private KeyboardInput keyboardInput;
    private Runnable onLevelWon = () -> {};
    private boolean winActionHandled;
    private volatile boolean paused;
    private Runnable onQuit = () -> {};
    private Runnable restartAction = () -> {};
    private Rectangle resumeButton = new Rectangle();
    private Rectangle restartButton = new Rectangle();
    private Rectangle quitButton = new Rectangle();
    private final Rectangle pauseToggleButton = new Rectangle();
    private final Rectangle finishProceedButton = new Rectangle();
    private final Rectangle finishMapButton = new Rectangle();
    private String finishProceedLabel = "PROCEED TO NEXT LEVEL";

    public GamePanel() {
        framebuffer = new BufferedImage(
                config.virtualWidth(),
                config.virtualHeight(),
                BufferedImage.TYPE_INT_ARGB
        );

        setFocusable(true);
        setDoubleBuffered(true);
        setBackground(Color.BLACK);
        setOpaque(true);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_ESCAPE && level != null
                        && !level.isLevelWon() && !level.isCinematicActive()) {
                    paused = !paused;
                    if (keyboardInput != null) keyboardInput.clear();
                    repaint();
                    return;
                }
                // The finish menu is controlled by its visible buttons.
            }
        });

        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {

                if (keyboardInput != null) {
                    keyboardInput.clear();
                }
            }
        });

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                Point point = e.getPoint();
                Level current = level;
                if (current != null && current.isLevelWon()) {
                    if (finishProceedButton.contains(point)) {
                        winActionHandled = true;
                        onLevelWon.run();
                    } else if (finishMapButton.contains(point)) onQuit.run();
                    return;
                }
                if (pauseToggleButton.contains(point) && current != null && !current.isCinematicActive()) {
                    paused = !paused;
                    if (keyboardInput != null) keyboardInput.clear();
                    requestFocusInWindow();
                    repaint();
                    return;
                }
                if (!paused) return;
                if (resumeButton.contains(point)) {
                    paused = false; requestFocusInWindow();
                } else if (restartButton.contains(point)) {
                    paused = false; restartAction.run(); requestFocusInWindow();
                } else if (quitButton.contains(point)) {
                    paused = false;
                    if (keyboardInput != null) keyboardInput.clear();
                    onQuit.run();
                }
                repaint();
            }
        });
    }

    public void startLevel(int levelID) {
        startLevel(levelID, () -> {});
    }

    public void startLevel(int levelID, Runnable onWin) {
        onLevelWon = onWin == null ? () -> {} : onWin;
        restartAction = () -> startLevel(levelID, onLevelWon);
        paused = false;
        winActionHandled = false;
        if (keyboardInput != null) {
            removeKeyListener(keyboardInput);
            keyboardInput.clear();
        }

        level = new Level(levelID);
        keyboardInput = level.getInput();
        addKeyListener(keyboardInput);

        // The camera always sees the virtual resolution.
        level.setViewportSize(
                config.virtualWidth(),
                config.virtualHeight()
        );

        requestFocusInWindow();
        repaint();
    }

    public void startRandomMaze(Maze maze, Runnable onWin) {
        onLevelWon = onWin == null ? () -> {} : onWin;
        restartAction = () -> startRandomMaze(maze, onLevelWon);
        paused = false;
        winActionHandled = false;
        if (keyboardInput != null) {
            removeKeyListener(keyboardInput);
            keyboardInput.clear();
        }
        level = new Level(maze);
        keyboardInput = level.getInput();
        addKeyListener(keyboardInput);
        level.setViewportSize(config.virtualWidth(), config.virtualHeight());
        requestFocusInWindow();
        repaint();
    }

    public void startCustomLevel(Path levelPath) {
        startCustomLevel(levelPath, () -> {});
    }

    public void startCustomLevel(Path levelPath, Runnable onWin) {
        onLevelWon = onWin == null ? () -> {} : onWin;
        restartAction = () -> startCustomLevel(levelPath, onLevelWon);
        paused = false;
        winActionHandled = false;
        if (keyboardInput != null) { removeKeyListener(keyboardInput); keyboardInput.clear(); }
        level = new Level(levelPath);
        keyboardInput = level.getInput();
        addKeyListener(keyboardInput);
        level.setViewportSize(config.virtualWidth(), config.virtualHeight());
        requestFocusInWindow();
        repaint();
    }

    public void updateGame(double deltaTime) {
        Level currentLevel = level;

        if (currentLevel == null) {
            return;
        }

        if (!paused) currentLevel.updateLevel(deltaTime);
    }

    private void renderFramebuffer() {
        Graphics2D g2 = framebuffer.createGraphics();

        try {
            g2.setComposite(AlphaComposite.Src);

            g2.setColor(Color.BLACK);

            g2.fillRect(
                    0,
                    0,
                    framebuffer.getWidth(),
                    framebuffer.getHeight()
            );

            g2.setComposite(AlphaComposite.SrcOver);

            g2.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
            );

            g2.setRenderingHint(
                    RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_SPEED
            );

            Level currentLevel = level;

            if (currentLevel != null) {
                currentLevel.renderLevel(g2);
            }
        } finally {
            g2.dispose();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        renderFramebuffer();

        Graphics2D g2 = (Graphics2D) g.create();

        try {
            g2.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
            );

            g2.setColor(Color.BLACK);

            g2.fillRect(
                    0,
                    0,
                    getWidth(),
                    getHeight()
            );

            int virtualWidth = config.virtualWidth();
            int virtualHeight = config.virtualHeight();

            int scale;

            if (config.integerScaling()) {
                scale = Math.max(
                        1,
                        Math.min(
                                getWidth() / virtualWidth,
                                getHeight() / virtualHeight
                        )
                );

            } else {
                scale = 0;
            }

            int renderWidth;
            int renderHeight;

            if (scale > 0) {
                renderWidth = virtualWidth * scale;
                renderHeight = virtualHeight * scale;
            } else {
                // Optional non-integer scaling mode.
                double scaleX = (double) getWidth() / virtualWidth;
                double scaleY = (double) getHeight() / virtualHeight;

                double fit = Math.min(scaleX, scaleY);

                renderWidth = (int) (virtualWidth * fit);
                renderHeight = (int) (virtualHeight * fit);
            }

            int offsetX = (getWidth() - renderWidth) / 2;
            int offsetY = (getHeight() - renderHeight) / 2;

            g2.drawImage(
                    framebuffer,
                    offsetX,
                    offsetY,
                    renderWidth,
                    renderHeight,
                    null
            );
            renderObjectiveOverlay(g2);
            if (level != null && !level.isLevelWon() && !level.isCinematicActive()) renderPauseToggle(g2);
            if (paused) renderPauseOverlay(g2);
        } finally {
            g2.dispose();
        }
    }

    private void renderPauseToggle(Graphics2D g2) {
        int x = getWidth() - 104;
        pauseToggleButton.setBounds(x, 18, 86, 42);
        g2.setColor(new Color(20, 14, 10, 220));
        g2.fillRoundRect(x, 18, 86, 42, 10, 10);
        g2.setColor(new Color(225, 177, 94));
        g2.drawRoundRect(x, 18, 86, 42, 10, 10);
        g2.setColor(new Color(255, 232, 190));
        g2.fillRoundRect(x + 12, 28, 4, 22, 2, 2);
        g2.fillRoundRect(x + 21, 28, 4, 22, 2, 2);
        g2.setFont(new Font("SansSerif", Font.BOLD, 13));
        g2.drawString("PAUSE", x + 34, 44);
    }

    private String formatTime(double seconds) {
        int total = (int) Math.max(0, seconds);
        return String.format("%02d:%02d", total / 60, total % 60);
    }

    private void renderFinishMenu(Graphics2D g2, Level current) {
        int width = getWidth(), height = getHeight();
        int panelWidth = Math.min(560, width - 40), panelHeight = 330;
        int x = (width - panelWidth) / 2, y = (height - panelHeight) / 2;
        g2.setColor(new Color(0, 0, 0, 205));
        g2.fillRect(0, 0, width, height);
        g2.setColor(new Color(24, 18, 15, 248));
        g2.fillRoundRect(x, y, panelWidth, panelHeight, 22, 22);
        g2.setStroke(new BasicStroke(3f));
        g2.setColor(new Color(225, 177, 94));
        g2.drawRoundRect(x, y, panelWidth, panelHeight, 22, 22);
        g2.setFont(new Font("Serif", Font.BOLD, 36));
        String title = "CONGRATULATIONS!";
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(new Color(255, 220, 150));
        g2.drawString(title, (width - fm.stringWidth(title)) / 2, y + 76);
        g2.setFont(new Font("SansSerif", Font.PLAIN, 19));
        String time = "Maze completion time: " + formatTime(current.getCompletionSeconds());
        fm = g2.getFontMetrics();
        g2.setColor(new Color(235, 215, 180));
        g2.drawString(time, (width - fm.stringWidth(time)) / 2, y + 132);
        int bw = Math.min(340, panelWidth - 70), bh = 52, bx = (width - bw) / 2;
        finishProceedButton.setBounds(bx, y + 174, bw, bh);
        finishMapButton.setBounds(bx, y + 238, bw, bh);
        drawPauseButton(g2, finishProceedButton, finishProceedLabel);
        drawPauseButton(g2, finishMapButton, "BACK TO CAMPAIGN MAP");
    }

    private void renderPauseOverlay(Graphics2D g2) {
        int width = getWidth();
        int height = getHeight();
        int panelWidth = Math.min(430, width - 40);
        int panelHeight = 330;
        int x = (width - panelWidth) / 2;
        int y = (height - panelHeight) / 2;

        g2.setColor(new Color(0, 0, 0, 175));
        g2.fillRect(0, 0, width, height);
        g2.setColor(new Color(24, 18, 15, 245));
        g2.fillRoundRect(x, y, panelWidth, panelHeight, 22, 22);
        g2.setColor(new Color(225, 177, 94));
        g2.setStroke(new BasicStroke(3f));
        g2.drawRoundRect(x, y, panelWidth, panelHeight, 22, 22);

        g2.setFont(new Font("Serif", Font.BOLD, 34));
        String title = "PAUSED";
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(new Color(255, 220, 150));
        g2.drawString(title, (width - fm.stringWidth(title)) / 2, y + 62);

        int buttonWidth = Math.min(280, panelWidth - 60);
        int buttonHeight = 48;
        int buttonX = (width - buttonWidth) / 2;
        int firstY = y + 92;
        resumeButton.setBounds(buttonX, firstY, buttonWidth, buttonHeight);
        restartButton.setBounds(buttonX, firstY + 62, buttonWidth, buttonHeight);
        quitButton.setBounds(buttonX, firstY + 124, buttonWidth, buttonHeight);
        drawPauseButton(g2, resumeButton, "RESUME");
        drawPauseButton(g2, restartButton, "RESTART LEVEL");
        drawPauseButton(g2, quitButton, "QUIT TO MAP");
        g2.setFont(new Font("SansSerif", Font.PLAIN, 13));
        String hint = "Press ESC to resume";
        g2.setColor(new Color(190, 175, 150));
        g2.drawString(hint, (width - g2.getFontMetrics().stringWidth(hint)) / 2, y + panelHeight - 18);
    }

    private void drawPauseButton(Graphics2D g2, Rectangle bounds, String label) {
        g2.setColor(new Color(75, 48, 29));
        g2.fillRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 12, 12);
        g2.setColor(new Color(225, 177, 94));
        g2.drawRoundRect(bounds.x, bounds.y, bounds.width, bounds.height, 12, 12);
        g2.setFont(new Font("SansSerif", Font.BOLD, 17));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(new Color(255, 232, 190));
        g2.drawString(label, bounds.x + (bounds.width - fm.stringWidth(label)) / 2,
                bounds.y + (bounds.height + fm.getAscent() - fm.getDescent()) / 2);
    }

    public void setFinishProceedLabel(String label) {
        finishProceedLabel = label == null || label.isBlank() ? "CONTINUE" : label;
    }

    public void setOnQuit(Runnable callback) {
        onQuit = callback == null ? () -> {} : callback;
    }

    public boolean isPaused() { return paused; }

    private void renderObjectiveOverlay(Graphics2D g2) {
        Level current = level;
        if (current == null) return;

        String status = current.getObjectiveStatus();
        g2.setFont(new Font("SansSerif", Font.BOLD, 16));
        FontMetrics metrics = g2.getFontMetrics();
        int boxWidth = metrics.stringWidth(status) + 28;
        int boxHeight = 36;
        g2.setColor(new Color(20, 14, 10, 210));
        g2.fillRoundRect(16, 16, boxWidth, boxHeight, 10, 10);
        g2.setColor(new Color(225, 177, 94));
        g2.drawRoundRect(16, 16, boxWidth, boxHeight, 10, 10);
        g2.drawString(status, 30, 39);

        if (current.isLevelWon()) {
            String title = "MAZE CLEARED!";
            String instruction = "Press ENTER or ESC to continue";
            Font oldFont = g2.getFont();
            g2.setFont(new Font("Serif", Font.BOLD, 34));
            FontMetrics titleMetrics = g2.getFontMetrics();
            int titleWidth = titleMetrics.stringWidth(title);
            int panelWidth = Math.max(titleWidth, g2.getFontMetrics(new Font("SansSerif", Font.PLAIN, 16)).stringWidth(instruction)) + 64;
            int panelHeight = 132;
            int x = (getWidth() - panelWidth) / 2;
            int y = (getHeight() - panelHeight) / 2;
            g2.setColor(new Color(15, 10, 8, 225));
            g2.fillRoundRect(x, y, panelWidth, panelHeight, 18, 18);
            g2.setColor(new Color(225, 177, 94));
            g2.drawRoundRect(x, y, panelWidth, panelHeight, 18, 18);
            g2.setColor(new Color(255, 220, 150));
            g2.drawString(title, (getWidth() - titleWidth) / 2, y + 55);
            g2.setFont(new Font("SansSerif", Font.PLAIN, 16));
            int instructionWidth = g2.getFontMetrics().stringWidth(instruction);
            g2.drawString(instruction, (getWidth() - instructionWidth) / 2, y + 94);
            g2.setFont(oldFont);
        }
    }
}