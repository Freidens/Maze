package UI.Components;

import javax.swing.*;
import java.awt.event.MouseWheelEvent;

/** Smoothly animates a scrollbar toward a wheel-selected position. */
public class SmoothScroller {
    private final JScrollBar scrollBar;
    private final Timer timer;
    private double currentPosition;
    private double targetPosition;
    private double SCROLL_AMOUNT;
    private double EASING;

    public SmoothScroller(JScrollBar scrollBar, double SCROLL_AMOUNT, double EASING) {
        this.scrollBar = scrollBar;
        this.SCROLL_AMOUNT = SCROLL_AMOUNT;
        this.EASING = EASING;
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
