package Utilities;

public record Hitbox(Position position, Dimension dimension) {
    public double getX(float xPos) {
        return position.x() + xPos;
    }
    public double getY(float yPos) {
        return position.y() + yPos;
    }
}