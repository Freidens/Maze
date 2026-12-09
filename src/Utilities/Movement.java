package Utilities;

import Game.Engine.Collision.CollisionManager;
import Game.Entities.Entity;

public class Movement {

    private final Entity entity;
    private CollisionManager collisionManager;

    public Movement(Entity entity) {
        this.entity = entity;
    }

    public void setCollisionManager(CollisionManager collisionManager) {
        this.collisionManager = collisionManager;
    }

    private void move(float dx, float dy) {
        float moveX = dx * entity.getSpeed();
        float moveY = dy * entity.getSpeed();

        if (collisionManager == null) {
            entity.setX(entity.getX() + moveX);
            entity.setY(entity.getY() + moveY);
            return;
        }

        collisionManager.move(entity, moveX, moveY);
    }

    public void up() {
        move(0, -1);
    }

    public void down() {
        move(0, 1);
    }

    public void left() {
        move(-1, 0);
    }

    public void right() {
        move(1, 0);
    }

    public void upLeft() {
        move(-0.7071068f, -0.7071068f);
    }

    public void upRight() {
        move(0.7071068f, -0.7071068f);
    }

    public void downLeft() {
        move(-0.7071068f, 0.7071068f);
    }

    public void downRight() {
        move(0.7071068f, 0.7071068f);
    }
}