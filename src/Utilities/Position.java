package Utilities;

public record Position(double x, double y) {

    public Position(int x, int y) {
        this((double) x, (double) y);
    }
}
