package io.github.spechurkin.red_companion.model;

import java.util.List;
import java.util.Objects;

public record DiceRoll(List<RolledDie> dice, int modifier, String notation) {
    public DiceRoll {
        dice = List.copyOf(dice);
        if (dice.isEmpty()) {
            throw new IllegalArgumentException("A roll must contain at least one die");
        }
        Objects.requireNonNull(notation, "notation");
    }

    public int diceTotal() {
        return dice.stream().mapToInt(RolledDie::contribution).sum();
    }

    public int total() {
        return modifier + diceTotal();
    }

    public DiceRoll withModifier(int value) {
        return new DiceRoll(dice, value, notation);
    }

    public String diceDescription() {
        var result = new StringBuilder();
        for (int index = 0; index < dice.size(); index++) {
            RolledDie die = dice.get(index);
            if (index == 0) {
                if (die.sign() < 0) {
                    result.append('−').append(' ');
                }
            } else {
                result.append(die.sign() > 0 ? " + " : " − ");
            }
            result.append(die.value());
        }
        return result.toString();
    }

    public String description() {
        if (modifier == 0) {
            return diceDescription();
        }
        return modifier + (dice.getFirst().sign() > 0 ? " + " : " − ") + diceDescription().replaceFirst("^−\\s*", "");
    }
}
