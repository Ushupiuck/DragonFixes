import cc.unilock.dragonfixes.compat.battletowers.TowerLootPolicy;

import java.util.Arrays;
import java.util.Collections;
import java.util.Random;

public final class TowerLootPolicyTest {
    private static void check(boolean value, String label) {
        if (!value) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        for (int floor = 1; floor <= 10; floor++) {
            check(TowerLootPolicy.tier(TowerLootPolicy.stage(floor, false, false)) == (floor - 1) / 2,
                    "ascending tier " + floor);
            check(TowerLootPolicy.tier(TowerLootPolicy.stage(11 - floor, true, false)) == (floor - 1) / 2,
                    "descending tier " + floor);
        }
        check(TowerLootPolicy.stage(4, false, true) == 10, "short tower boss");
        int[] expectedRolls = {3, 3, 4, 4, 5, 5, 6, 6, 7, 9};
        for (int stage = 1; stage <= 10; stage++) {
            check(TowerLootPolicy.rollsPerHalf(stage) == expectedRolls[stage - 1], "roll budget stage " + stage);
            int undergroundStage = TowerLootPolicy.stage(11 - stage, true, false);
            check(TowerLootPolicy.rollsPerHalf(undergroundStage) == expectedRolls[stage - 1],
                    "underground roll budget stage " + stage);
        }
        check(TowerLootPolicy.rollsPerHalf(TowerLootPolicy.stage(4, false, true)) == 9, "short tower boss budget");
        check(TowerLootPolicy.rollsPerHalf(0) == 3 && TowerLootPolicy.rollsPerHalf(11) == 9, "clamped roll budget");
        check(TowerLootPolicy.range(5, 5) == 1 && TowerLootPolicy.range(3, 5) == 3, "inclusive amounts");
        check(TowerLootPolicy.range(3, 0) == 1, "invalid upper bound");
        // Each half gets a fresh traversal; skipped entries still advance the cursor.
        for (int attempts : new int[] {7, 14}) {
            int cursor = 0;
            for (int half = 0; half < 2; half++) {
                int visited = 0;
                for (int attempt = 0; attempt < attempts; attempt++) {
                    cursor = TowerLootPolicy.cursorForAttempt(cursor, attempt);
                    if (cursor < 5) {
                        check(cursor == visited++, "entry order, half " + half);
                    }
                    cursor++;
                }
                check(visited == 5, "both halves see every configured entry, attempts " + attempts);
            }
        }
        boolean[] occupied = new boolean[27];
        occupied[25] = true;
        occupied[26] = true;
        check(TowerLootPolicy.firstEmptySlot(27, 25, slot -> !occupied[slot]) == 0, "collision and wraparound");
        Arrays.fill(occupied, true);
        check(TowerLootPolicy.firstEmptySlot(27, 5, slot -> !occupied[slot]) == -1, "full chest is not overwritten");
        check(TowerLootPolicy.firstEmptySlot(0, 0, slot -> true) == -1, "empty inventory");
        Random rng = new Random(42);
        check(TowerLootPolicy.choose(Collections.<Integer>emptyList(), n -> n, rng) == null, "empty pool");
        int heavy = 0;
        for (int i = 0; i < 100000; i++) {
            int value = TowerLootPolicy.choose(Arrays.asList(0, 1, 3), n -> n, rng);
            check(value != 0, "zero-weight entry");
            if (value == 3) heavy++;
        }
        check(heavy > 74000 && heavy < 76000, "weighted selection");
        System.out.println("Battle Towers floor mapping, ranges and weighted selection passed");
    }
}
