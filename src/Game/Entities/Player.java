package Game.Entities;

import Audio.AudioManager;

import Game.Engine.Inputs.KeyboardInput;
import Game.Engine.Collision.CollisionManager;
import Utilities.*;
import Utilities.Dimension;

import java.awt.*;
import java.awt.image.BufferedImage;

public class Player extends Entity {

    private Actions state;
    private final Animation animation;
    private double footstepTimer;
    private boolean alternateFootstep;

    public Player(Position position, Dimension dimension, int speed) {
        super(position, dimension, createHitbox(dimension), speed);

        EntityAction actions = new EntityAction("sprites/player/Player.png");
        animation = new Animation(actions);
        state = Actions.IDLE;
    }


    private static Hitbox createHitbox(Dimension dimension) {
        double scaleX = dimension.width() / 128.0;
        double scaleY = dimension.height() / 128.0;

        return new Hitbox(
                new Position(48 * scaleX, 90 * scaleY),
                new Dimension(
                        (int) Math.round(32 * scaleX),
                        (int) Math.round(34 * scaleY)
                )
        );
    }

    public void setCollisionManager(CollisionManager collisionManager) {
        movement.setCollisionManager(collisionManager);
    }

    public void updatePlayer(KeyboardInput K) {
        updatePlayer(K, 1.0 / 60.0);
    }

    public void updatePlayer(KeyboardInput K, double deltaTime) {
        boolean moving = K.up || K.down || K.left || K.right;
        if (moving) {
            footstepTimer -= Math.max(0, deltaTime);
            if (footstepTimer <= 0) {
                AudioManager.get().playEffect(alternateFootstep ? "sfx/step_2" : "sfx/step_1");
                alternateFootstep = !alternateFootstep;
                footstepTimer = 0.34;
            }
        } else {
            footstepTimer = 0;
        }
        if (K.up && K.left) {
            movement.upLeft();
            state = Actions.MOVING_LEFT;
        } else if (K.up && K.right) {
            movement.upRight();
            state = Actions.MOVING_RIGHT;
        } else if (K.down && K.left) {
            movement.downLeft();
            state = Actions.MOVING_LEFT;
        } else if (K.down && K.right) {
            movement.downRight();
            state = Actions.MOVING_RIGHT;
        } else if (K.up) {
            movement.up();
            state = Actions.MOVING_UP;
        } else if (K.down) {
            movement.down();
            state = Actions.MOVING_DOWN;
        } else if (K.left) {
            movement.left();
            state = Actions.MOVING_LEFT;
        } else if (K.right) {
            movement.right();
            state = Actions.MOVING_RIGHT;
        } else {
            state = Actions.IDLE;
        }

        animation.updateAnimation(state);
    }

    public void updateCinematicAnimation(Actions action) {
        state = action;
        animation.updateAnimation(action);
    }

    public void renderPlayer(Graphics g2) {
        BufferedImage frame = animation.getCurrentFrame();

        g2.drawImage(
                frame,
                (int) getX(),
                (int) getY(),
                dimension.width(),
                dimension.height(),
                null
        );
    }

    public Rectangle getBounds() {
        return new Rectangle(
                (int) hitbox.getX(getX()),
                (int) hitbox.getY(getY()),
                hitbox.dimension().width(),
                hitbox.dimension().height()
        );
    }
}
