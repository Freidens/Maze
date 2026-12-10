package UI.panel;

import Game.Engine.Inputs.MouseInput;
import UI.Components.Background;
import UI.Components.Button;

import javax.swing.*;
import java.awt.*;

public class Panel extends JPanel implements Scrollable {

    private final Background background;
    private final Button[] buttons;
    private final InnerPanel[] panels;

    private CardLayout layout;
    private JPanel container;

    private final MouseInput mouseInput;

    public Panel(Background background, Button[] buttons, InnerPanel[] panels) {
        this.background = background;
        this.buttons = buttons;
        this.panels = panels;

        mouseInput = new MouseInput();
        setLayout(null);

        if (panels.length != 0) {
            layout = new CardLayout();
            container = new JPanel(layout);
            container.setOpaque(false);
            initializePanels();
            add(container);
        }

        addMouseListener(mouseInput);
        addMouseMotionListener(mouseInput);
    }

    public void initializePanels() {
        for (int i = 0; i < panels.length; i++) {
            container.add(panels[i], String.valueOf(i + 1));
        }
        changePanel("1");
    }

    public void changePanel(String panel) {
        if (container != null) {
            layout.show(container, panel);
            container.revalidate();
            container.repaint();
        }
    }

    public void setButtonLocked(String actionCommand, boolean locked) {
        for (Button button : buttons) {
            if (button.getCommand().equals(actionCommand)) {
                if (locked) button.lock();
                else button.unlock();
                repaint();
                return;
            }
        }
    }

    public synchronized void updatePanel() {
        for (InnerPanel innerPanel : panels) {
            innerPanel.updateInnerPanel(mouseInput);
        }

        for (Button button : buttons) {
            button.updateButton(mouseInput);
        }
    }

    @Override
    public void doLayout() {
        super.doLayout();

        if (container != null) {
            container.setBounds(0, 0, getWidth(), getHeight());
        }
    }

    @Override
    public synchronized void paintComponent(Graphics g) {
        super.paintComponent(g);

        Graphics2D g2 =(Graphics2D) g.create();

        background.renderBackground(g2);
        for (Button button : buttons) {
            button.renderButton(g2);
        }

        g2.dispose();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(
                background.image().getWidth(),
                background.image().getHeight()
        );
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(1280, 720);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
        return 40;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
        return orientation == SwingConstants.HORIZONTAL
                ? visibleRect.width - 40
                : visibleRect.height - 40;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return false;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return true;
    }
}