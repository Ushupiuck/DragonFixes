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

    // Angelica/Celeritas copies only two blocks beyond the rendered section.
    // Keep orientation independent of the size and location of the render slice.
    private static final int SUPPORT_LOOKAHEAD = 2;

    private CrystalColumn() {}

    // Offsets are relative to the crystal being rendered. Only inspect its own column.
    private static int sample(int y, int offset, IntUnaryOperator blocks) {
        int target = y + offset;
        return target < 0 || target > 255 ? 0 : blocks.applyAsInt(offset);
    }

    private static int supportDistance(int y, int step, int adjacent, IntUnaryOperator blocks) {
        int distance = 1;
        int value = adjacent;
        while (distance < SUPPORT_LOOKAHEAD && (value & CAVE_CRYSTAL) != 0) {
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

        // Nearby ceiling anchors point down; nearby floor anchors point up.
        // Both anchors prefer the nearer one, with upright as the tie/default.
        // More distant anchors may be outside the render snapshot. The local
        // join flags still guarantee a full-width shaft at every shared face.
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
