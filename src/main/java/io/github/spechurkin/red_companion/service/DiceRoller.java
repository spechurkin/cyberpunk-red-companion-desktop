package io.github.spechurkin.red_companion.service;

import io.github.spechurkin.red_companion.model.DiceRoll;
import io.github.spechurkin.red_companion.model.DieType;
import io.github.spechurkin.red_companion.model.RolledDie;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;

public final class DiceRoller {
    private static final Pattern D6_EXPRESSION = Pattern.compile("(?i)(\\d+)\\s*[dд]6");
    private static final int MAX_DICE = 20;

    private final RandomGenerator random;

    public DiceRoller() {
        this(RandomGenerator.getDefault());
    }

    public DiceRoller(RandomGenerator random) {
        this.random = random;
    }

    public static String humanityLossNotation(int averageLoss) {
        return switch (averageLoss) {
            case 2 -> "1d6/2";
            case 3 -> "1d6";
            case 7 -> "2d6";
            case 14 -> "4d6";
            default -> "";
        };
    }

    public static List<Integer> d6Counts(String expression) {
        if (expression == null || expression.isBlank()) {
            return List.of();
        }
        var counts = new LinkedHashSet<Integer>();
        var matcher = D6_EXPRESSION.matcher(expression);
        while (matcher.find()) {
            String digits = matcher.group(1);
            int first = 0;
            while (first < digits.length() && digits.charAt(first) == '0') {
                first++;
            }
            if (first < digits.length() && digits.length() - first <= 2) {
                int count = Integer.parseInt(digits, first, digits.length(), 10);
                if (count <= MAX_DICE) {
                    counts.add(count);
                }
            }
        }
        return List.copyOf(counts);
    }

    public DiceRoll rollExplodingD10() {
        RolledDie first = next(DieType.D10, 1);
        if (first.value() == 10) {
            return new DiceRoll(List.of(first, next(DieType.D10, 1)), 0, "1d10");
        }
        if (first.value() == 1) {
            return new DiceRoll(List.of(first, next(DieType.D10, -1)), 0, "1d10");
        }
        return new DiceRoll(List.of(first), 0, "1d10");
    }

    public DiceRoll rollD6(int count) {
        if (count < 1 || count > MAX_DICE) {
            throw new IllegalArgumentException("D6 count must be between 1 and " + MAX_DICE);
        }
        var dice = java.util.stream.IntStream.range(0, count)
                .mapToObj(index -> next(DieType.D6, 1))
                .toList();
        return new DiceRoll(dice, 0, count + "d6");
    }

    public HumanityLossRoll rollHumanityLoss(int averageLoss) {
        String notation = humanityLossNotation(averageLoss);
        int diceCount = switch (averageLoss) {
            case 2, 3 -> 1;
            case 7 -> 2;
            case 14 -> 4;
            default -> throw new IllegalArgumentException("Unsupported average Humanity Loss: " + averageLoss);
        };
        int divisor = averageLoss == 2 ? 2 : 1;
        return new HumanityLossRoll(rollD6(diceCount), notation, divisor);
    }

    private RolledDie next(DieType type, int sign) {
        return new RolledDie(type, random.nextInt(1, type.sides() + 1), sign);
    }

    public record HumanityLossRoll(DiceRoll diceRoll, String notation, int divisor) {
        public int total() {
            return (diceRoll.diceTotal() + divisor - 1) / divisor;
        }

        public String description() {
            String division = divisor > 1 ? " ÷ " + divisor + " (вверх)" : "";
            return notation.toUpperCase(Locale.ROOT) + "  //  " + diceRoll.diceDescription() + division + " = " + total();
        }
    }
}
