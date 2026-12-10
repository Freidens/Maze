
package Game.Screen;

import Game.Engine.Inputs.KeyboardInput;
import Game.Level.Level;
import Utilities.GameConfig;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

public class GamePanel extends JPanel {

    private final GameConfig config = GameConfig.get();

    private final BufferedImage framebuffer;

    private volatile Level level;
    private KeyboardInput keyboardInput;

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

    public void startCustomLevel(Path levelPath) {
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
        } finally {
            g2.dispose();
        }
    }
}