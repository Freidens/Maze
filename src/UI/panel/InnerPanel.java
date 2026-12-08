package UI.panel;

import Game.Engine.Inputs.MouseInput;
import Utilities.Dimension;
import Utilities.Position;
import UI.Components.Button;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

public class InnerPanel extends JPanel {

    private final BufferedImage image;
    private final Position position;
    private final Dimension dimension;
    private final Button[] buttons;

    public InnerPanel(BufferedImage image, Position position, Dimension dimension, Button[] buttons) {
        this.image = image;
        this.position = position;
        this.dimension = dimension;
        this.buttons = buttons;
        setOpaque(false);
    }

    public void updateInnerPanel(MouseInput mouseInput) {
        for (Button button : buttons) {
            button.updateButton(mouseInput);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        g2.drawImage(
                image,
                (int) position.x(),
                (int) position.y(),
                dimension.width(),
                dimension.height(),
                null
        );

        for (Button button : buttons) {
            button.renderButton(g2);
        }

        g2.dispose();
    }
}