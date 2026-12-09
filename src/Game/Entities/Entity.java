package Game.Entities;

import Utilities.Dimension;
import Utilities.Hitbox;
import Utilities.Movement;
import Utilities.Position;

public abstract class Entity {

    private float x;
    private float y;
    private final int speed;

    protected final Dimension dimension;
    protected final Hitbox hitbox;
    protected final Movement movement;

    public Entity(Position position, Dimension dimension, Hitbox hitbox, int speed) {
        this.x = (float) position.x();
        this.y = (float) position.y();
        this.speed = speed;
        this.dimension = dimension;
        this.hitbox = hitbox;
        this.movement = new Movement(this);
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public int getSpeed() {
        return speed;
    }

    public void setX(float x) {
        this.x = x;
    }

    public void setY(float y) {
        this.y = y;
    }

    public Dimension getDimension() {
        return dimension;
    }

    public Hitbox getHitbox() {
        return hitbox;
    }
}