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
        check(TowerLootPolicy.rollsPerHalf(10) == 3 && TowerLootPolicy.rollsPerHalf(9) == 2, "roll budget");
        check(TowerLootPolicy.range(5, 5) == 1 && TowerLootPolicy.range(3, 5) == 3, "inclusive amounts");
        check(TowerLootPolicy.range(3, 0) == 1, "invalid upper bound");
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
