package UI.Components;

import javax.swing.*;
import java.awt.event.MouseWheelEvent;

/** Smoothly animates a scrollbar toward a wheel-selected position. */
public class SmoothScroller {
    private final JScrollBar scrollBar;
    private final Timer timer;
    private double currentPosition;
    private double targetPosition;
    private static final double SCROLL_AMOUNT = 100.0;
    private static final double EASING = 0.01;

    public SmoothScroller(JScrollBar scrollBar) {
        this.scrollBar = scrollBar;
        currentPosition = scrollBar.getValue();
        targetPosition = currentPosition;
        timer = new Timer(16, e -> update());
    }

    public void handleWheel(MouseWheelEvent e) {
        targetPosition += e.getPreciseWheelRotation() * SCROLL_AMOUNT;
        clampTarget();
        if (!timer.isRunning()) timer.start();
        e.consume();
    }

    private void clampTarget() {
        int max = Math.max(0, scrollBar.getMaximum() - scrollBar.getVisibleAmount());
        targetPosition = Math.max(0, Math.min(targetPosition, max));
    }

    private void update() {
        clampTarget();
        currentPosition += (targetPosition - currentPosition) * EASING;
        if (Math.abs(targetPosition - currentPosition) < 0.5) {
            currentPosition = targetPosition;
            timer.stop();
        }
        scrollBar.setValue((int)Math.round(currentPosition));
    }
}
