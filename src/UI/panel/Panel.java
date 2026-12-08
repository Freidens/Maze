package UI.panel;

import Game.Engine.Inputs.MouseInput;
import UI.Components.Background;
import UI.Components.Button;

import javax.swing.*;
import java.awt.*;

public class Panel extends JPanel {

    private final Background background;
    private final Button[] buttons;

    private final MouseInput mouseInput;

    public Panel(Background background, Button[] buttons) {
        this.background = background;
        this.buttons = buttons;

        mouseInput = new MouseInput();

        addMouseListener(mouseInput);
        addMouseMotionListener(mouseInput);
    }

    public synchronized void updatePanel() {
        for (Button button : buttons) {
            button.update(mouseInput);
        }
    }

    @Override
    public synchronized void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 =(Graphics2D) g;

        background.renderBackground(g2);
        for (Button button : buttons) {
            button.renderButton(g2);
        }

        g2.dispose();
    }
}
