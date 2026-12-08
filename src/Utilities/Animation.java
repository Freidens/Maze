package Utilities;

import Game.Entities.Actions;

import java.awt.image.BufferedImage;

public class Animation {

    private final EntityAction actions;
    private Actions currentAction;

    private int index;
    private int tick;

    private BufferedImage[] currentFrames;

    public Animation(EntityAction actions) {
        this.actions = actions;
        currentAction = Actions.IDLE;
        currentFrames = actions.getAction(currentAction);
    }

    public void updateAnimation(Actions newAction) {
        if (currentAction != newAction) {
            currentAction = newAction;
            currentFrames = actions.getAction(currentAction);
            index = 0;
            tick = 0;
        }

        tick++;

        int speed = 10;
        if (tick >= speed) {
            tick = 0;
            index = (index + 1) % currentFrames.length;
        }
    }

    public BufferedImage getCurrentFrame() {
        return currentFrames[index];
    }
}
