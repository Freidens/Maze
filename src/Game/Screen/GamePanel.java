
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
import java.awt.image.BufferedImage;
import java.nio.file.Path;

public class GamePanel extends JPanel {

    private final GameConfig config = GameConfig.get();

    private final BufferedImage framebuffer;

    private volatile Level level;
    private KeyboardInput keyboardInput;
    private Runnable onLevelWon = () -> {};
    private boolean winActionHandled;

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
                Level current = level;
                if (current != null && current.isLevelWon()
                        && (e.getKeyCode() == KeyEvent.VK_ENTER || e.getKeyCode() == KeyEvent.VK_ESCAPE)
                        && !winActionHandled) {
                    winActionHandled = true;
                    onLevelWon.run();
                }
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
    }

    public void startLevel(int levelID) {
        startLevel(levelID, () -> {});
    }

    public void startLevel(int levelID, Runnable onWin) {
        onLevelWon = onWin == null ? () -> {} : onWin;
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

        currentLevel.updateLevel(deltaTime);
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
        } finally {
            g2.dispose();
        }
    }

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