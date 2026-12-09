import UI.Frame;
import Utilities.GameConfig;

import javax.swing.*;
import java.util.concurrent.locks.LockSupport;

public class Launcher implements Runnable {

    private volatile boolean running = false;
    private volatile Frame frame;

    Launcher() {
        SwingUtilities.invokeLater(() -> {
            frame = new Frame();
            startGameLoop();
        });
    }

    private void startGameLoop() {
        running = true;
        Thread gameThread = new Thread(this);
        gameThread.start();
    }

    private void update(double deltaTime) {
        frame.updateCurrentPanel(deltaTime);
    }


    @Override
    public void run() {
        GameConfig config = GameConfig.get();

        int FPS_SET = config.framesPerSecond();
        int UPS_SET = config.updatesPerSecond();

        double timePerFrame = 1_000_000_000.0 / FPS_SET;
        double timePerUpdate = 1_000_000_000.0 / UPS_SET;

        long previousTime = System.nanoTime();

        double deltaU = 0;
        double deltaF = 0;

        while (running) {
            long currentTime = System.nanoTime();
            long elapsedTime = currentTime - previousTime;

            deltaU += elapsedTime / timePerUpdate;
            deltaF += elapsedTime / timePerFrame;

            previousTime = currentTime;

            while (deltaU >= 1 && running) {
                update(1.0 / UPS_SET);
                deltaU--;
            }

            if (deltaF >= 1) {
                frame.repaint();
                deltaF--;
            }

            LockSupport.parkNanos(500_000);
        }
    }

    public static void main(String[] args) {
        new Launcher();
    }
}