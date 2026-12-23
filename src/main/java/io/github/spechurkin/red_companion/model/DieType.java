package io.github.spechurkin.red_companion.model;

public enum DieType {
    D6(6),
    D10(10);

    private final int sides;

    DieType(int sides) {
        this.sides = sides;
    }

    public int sides() {
        return sides;
    }
}
