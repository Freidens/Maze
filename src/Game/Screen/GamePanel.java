
package Game.Screen;

import Game.Engine.Inputs.KeyboardInput;
import Game.Level.Level;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

public class GamePanel extends JPanel {

    private volatile Level level;
    private KeyboardInput keyboardInput;

    public GamePanel() {
        setFocusable(true);
        setDoubleBuffered(true);
        setBackground(Color.BLACK);

        // Update camera viewport when the panel is resized.
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                updateViewport();
            }
        });

        // Prevent stuck movement keys when focus is lost.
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
        // Detach previous input listener.
        if (keyboardInput != null) {
            removeKeyListener(keyboardInput);
        }

        // Load the requested level.
        level = new Level(levelID);

        // Attach the new level's input listener.
        keyboardInput = level.getInput();
        addKeyListener(keyboardInput);

        updateViewport();

        requestFocusInWindow();
        repaint();
    }

    public void updateGame() {
        if (level == null) return;
        level.updateLevel();
    }

    private void updateViewport() {
        if (level == null) return;
        level.setViewportSize(getWidth(), getHeight());
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (level == null) return;

        Graphics2D g2 = (Graphics2D) g.create();

        try {
            level.renderLevel(g2);
        } finally {
            g2.dispose();
        }
    }
}