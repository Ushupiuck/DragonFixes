package cc.unilock.dragonfixes.compat.battletowers;

import java.util.List;
import java.util.Random;
import java.util.function.IntPredicate;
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
        int clampedStage = Math.max(1, Math.min(10, stage));
        // Additional Roguelike rolls per physical chest, not a replacement for native tower loot.
        return clampedStage == 10 ? 9 : 3 + tier(clampedStage);
    }

    // The original manager consumes an entry even when its probability roll fails.
    // Reset only at the beginning of each physical chest's attempt loop.
    public static int cursorForAttempt(int cursor, int attempt) {
        return attempt == 0 ? 0 : cursor;
    }

    public static int firstEmptySlot(int size, int start, IntPredicate empty) {
        for (int i = 0; i < size; i++) {
            int slot = (start + i) % size;
            if (empty.test(slot)) return slot;
        }
        return -1;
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
