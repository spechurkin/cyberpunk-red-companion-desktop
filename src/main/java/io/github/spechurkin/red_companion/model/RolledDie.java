package io.github.spechurkin.red_companion.model;

import java.util.Objects;

public record RolledDie(DieType type, int value, int sign) {
    public RolledDie {
        Objects.requireNonNull(type, "type");
        if (value < 1 || value > type.sides()) {
            throw new IllegalArgumentException("Die value is outside its range: " + value);
        }
        if (sign != 1 && sign != -1) {
            throw new IllegalArgumentException("Die sign must be 1 or -1");
        }
    }

    public int contribution() {
        return value * sign;
    }
}
