package Utilities;

import Game.Entities.Entity;

public class Movement {

    private final Entity entity;

    public Movement(Entity entity) {
        this.entity = entity;
    }

    private void move(float dx, float dy) {
        entity.setX(entity.getX() + (dx * entity.getSpeed()));
        entity.setY(entity.getY() + (dy * entity.getSpeed()));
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
