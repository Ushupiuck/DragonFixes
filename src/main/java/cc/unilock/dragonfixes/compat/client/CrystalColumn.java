package cc.unilock.dragonfixes.compat.client;

import java.util.function.IntUnaryOperator;

/** Orientation and local mesh joins for a vertical column of cave crystals. */
public final class CrystalColumn {
    public static final int CAVE_CRYSTAL = 1;
    public static final int OTHER_CRYSTAL = 2;
    public static final int SUPPORT = 4;

    public static final int FLIP = 1;
    public static final int EXTEND_TIP = 2;
    public static final int JOIN_BASE = 4;

    private CrystalColumn() {}

    // Offsets are relative to the crystal being rendered. Only inspect its own column.
    private static int sample(int y, int offset, IntUnaryOperator blocks) {
        int target = y + offset;
        return target < 0 || target > 255 ? 0 : blocks.applyAsInt(offset);
    }

    private static int supportDistance(int y, int step, int adjacent, IntUnaryOperator blocks) {
        int distance = 1;
        int value = adjacent;
        while ((value & CAVE_CRYSTAL) != 0) {
            distance++;
            value = sample(y, distance * step, blocks);
        }
        return (value & SUPPORT) != 0 ? distance : Integer.MAX_VALUE;
    }

    public static int resolve(int y, IntUnaryOperator blocks) {
        int above = sample(y, 1, blocks);
        int below = sample(y, -1, blocks);
        int floor = supportDistance(y, -1, below, blocks);
        int ceiling = supportDistance(y, 1, above, blocks);

        // Hanging-only columns grow down; floor-only columns grow up.
        // With both anchors, grow towards each other, preferring up on a tie.
        // Unsupported columns retain the original upright default.
        boolean flip = ceiling < floor;
        int tip = flip ? below : above;
        int base = flip ? above : below;
        // A neighboring cave crystal occupies the whole shaft at this boundary
        // even if it faces the opposite direction. Never compare element metadata.
        return (flip ? FLIP : 0)
                | ((tip & CAVE_CRYSTAL) != 0 ? EXTEND_TIP : 0)
                | ((base & (CAVE_CRYSTAL | OTHER_CRYSTAL)) != 0 ? JOIN_BASE : 0);
    }
}
