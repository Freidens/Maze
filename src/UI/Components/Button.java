package UI.Components;

import Game.Engine.Inputs.MouseInput;
import Utilities.Dimension;
import Utilities.Position;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.image.BufferedImage;

public class Button {

    private final ActionListener listener;
    private final String command;

    private final BufferedImage[] image;
    private BufferedImage currentImage;

    private final Position position;
    private final Dimension dimension;

    private volatile boolean isLocked;
    private boolean wasPressed = false;

    public Button(BufferedImage[] image, Position position, Dimension dimension, ActionListener listener, String command, boolean isLocked) {
        this.image = image;
        this.position = position;
        this.dimension = dimension;
        this.listener = listener;
        this.command = command;
        this.isLocked = isLocked;
        this.currentImage = image[0];
    }

    public String getCommand() { return command; }

    public void unlock() {
        isLocked = false;
    }

    public void lock() {
        isLocked = true;
    }

    private void click() {
        if (listener != null) {
            SwingUtilities.invokeLater(
                    () -> listener.actionPerformed(
                            new ActionEvent(
                                    this,
                                    ActionEvent.ACTION_PERFORMED,
                                    command
                            )
                    )
            );
        }
    }

    public void updateButton(MouseInput M) {
        boolean isHovered = new Rectangle(
                (int) position.x(),
                (int) position.y(),
                dimension.width(),
                dimension.height()
        ).contains(M.getXPos(), M.getYPos());

        boolean isPressed = isHovered && M.isPressed();

        if (isLocked) {
            currentImage = image[3];
            wasPressed = false;
            return;
        }

        if (isPressed) {
            currentImage = image[2];
            if (!wasPressed) click();
        } else if (isHovered) currentImage = image[1];
        else currentImage = image[0];

        wasPressed = isPressed;
    }

    public void renderButton(Graphics2D g2) {
        g2.drawImage(
                currentImage,
                (int) position.x(),
                (int) position.y(),
                dimension.width(),
                dimension.height(),
                null
        );
    }
}