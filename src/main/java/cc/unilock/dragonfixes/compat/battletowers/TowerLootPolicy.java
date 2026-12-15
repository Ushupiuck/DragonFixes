package cc.unilock.dragonfixes.compat.battletowers;

import java.util.List;
import java.util.Random;
import java.util.function.ToIntFunction;

public final class TowerLootPolicy {
    private TowerLootPolicy() {}

    // Same progression index as the original generator, including short towers.
    public static int stage(int floor, boolean underground, boolean topFloor) {
        int stage = underground ? (floor == 1 ? 10 : Math.abs(11 - floor)) : (topFloor ? 10 : floor);
        return Math.max(1, Math.min(10, stage));
    }

    public static int tier(int stage) {
        return (Math.max(1, Math.min(10, stage)) - 1) / 2;
    }

    public static int rollsPerHalf(int stage) {
        return stage == 10 ? 3 : 2;
    }

    public static int range(int minimum, int maximum) {
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, (long) maximum - minimum + 1));
    }

    public static <T> T choose(List<T> entries, ToIntFunction<T> weight, Random random) {
        long total = 0;
        for (T entry : entries) total += Math.max(0, weight.applyAsInt(entry));
        if (total == 0) return null;
        long selected = (long) (random.nextDouble() * total);
        for (T entry : entries) {
            selected -= Math.max(0, weight.applyAsInt(entry));
            if (selected < 0) return entry;
        }
        return null;
    }
}
