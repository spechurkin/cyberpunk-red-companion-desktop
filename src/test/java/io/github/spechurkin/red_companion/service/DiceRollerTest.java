package io.github.spechurkin.red_companion.service;

import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiceRollerTest {
    @Test
    void rollsAnExtraPositiveD10AfterTen() {
        var roll = new DiceRoller(new SequenceRandom(10, 7)).rollExplodingD10();

        assertEquals(17, roll.total());
        assertEquals("10 + 7", roll.diceDescription());
        assertEquals(2, roll.dice().size());
        assertEquals(1, roll.dice().getLast().sign());
    }

    @Test
    void subtractsAnExtraD10AfterOne() {
        var roll = new DiceRoller(new SequenceRandom(1, 8)).rollExplodingD10();

        assertEquals(-7, roll.total());
        assertEquals("1 − 8", roll.diceDescription());
        assertEquals(-1, roll.dice().getLast().sign());
    }

    @Test
    void rollsEveryD6InAWeaponDamageExpression() {
        var roll = new DiceRoller(new SequenceRandom(2, 4, 6)).rollD6(3);

        assertEquals(12, roll.total());
        assertEquals("2 + 4 + 6", roll.diceDescription());
        assertEquals("3d6", roll.notation());
    }

    @Test
    void extractsEveryDistinctD6OptionInDisplayOrder() {
        assertEquals(java.util.List.of(2, 4), DiceRoller.d6Counts("2d6/4d6"));
        assertEquals(java.util.List.of(5, 8), DiceRoller.d6Counts("5D6 / 8д6 / 5d6"));
        assertEquals(java.util.List.of(), DiceRoller.d6Counts("—"));
        assertEquals(java.util.List.of(3), DiceRoller.d6Counts("999999999999999999999d6 / 3d6"));
        assertEquals(java.util.List.of(3), DiceRoller.d6Counts("000000000000000000003d6"));
    }

    @Test
    void rollsHumanityLossFromCatalogAverage() {
        var halfDie = new DiceRoller(new SequenceRandom(5)).rollHumanityLoss(2);
        var twoDice = new DiceRoller(new SequenceRandom(4, 6)).rollHumanityLoss(7);

        assertEquals(3, halfDie.total());
        assertEquals("1D6/2  //  5 ÷ 2 (вверх) = 3", halfDie.description());
        assertEquals(10, twoDice.total());
        assertEquals("2D6  //  4 + 6 = 10", twoDice.description());
    }

    @Test
    void mapsEveryCatalogHumanityAverageToItsDiceNotation() {
        assertEquals("1d6/2", DiceRoller.humanityLossNotation(2));
        assertEquals("1d6", DiceRoller.humanityLossNotation(3));
        assertEquals("2d6", DiceRoller.humanityLossNotation(7));
        assertEquals("4d6", DiceRoller.humanityLossNotation(14));
        assertEquals("", DiceRoller.humanityLossNotation(0));
    }

    private static final class SequenceRandom implements RandomGenerator {
        private final int[] values;
        private int index;

        private SequenceRandom(int... values) {
            this.values = values;
        }

        @Override
        public int nextInt(int origin, int bound) {
            int value = values[index++];
            if (value < origin || value >= bound) {
                throw new AssertionError("Value " + value + " is outside [" + origin + ", " + bound + ")");
            }
            return value;
        }

        @Override
        public long nextLong() {
            return 0;
        }
    }
}
