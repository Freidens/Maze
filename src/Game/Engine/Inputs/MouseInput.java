package Game.Engine.Inputs;

import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.MouseMotionListener;

public class MouseInput implements MouseListener, MouseMotionListener {

    private volatile int mouseXPosition;
    private volatile int mouseYPosition;

    private volatile boolean mousePressed;

    @Override
    public void mouseClicked(MouseEvent e) {

    }

    @Override
    public void mousePressed(MouseEvent e) {
        mouseXPosition = e.getX();
        mouseYPosition = e.getY();
        mousePressed = true;
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        mouseXPosition = e.getX();
        mouseYPosition = e.getY();
        mousePressed = false;
    }

    @Override
    public void mouseEntered(MouseEvent e) {

    }

    @Override
    public void mouseExited(MouseEvent e) {
        mousePressed = false;
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        mouseXPosition = e.getX();
        mouseYPosition = e.getY();
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        mouseXPosition = e.getX();
        mouseYPosition = e.getY();
    }

    public int getXPos() {
        return mouseXPosition;
    }

    public int getYPos() {
        return mouseYPosition;
    }

    public boolean isPressed() {
        return mousePressed;
    }
}
