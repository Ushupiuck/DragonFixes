package cc.unilock.dragonfixes.compat.worldgen;

/** Coordinates of a vanilla-style 16x16x8 lake mask. */
public final class LakeExcavation {
    @FunctionalInterface
    public interface ProtectedBlock {
        boolean test(int x, int y, int z);
    }

    private LakeExcavation() {}

    public static boolean isClear(boolean[] mask, boolean lavaShell, ProtectedBlock block) {
        if (mask == null || mask.length != 2048) return false;
        // Vanilla stores Y contiguously, then Z, then X. Keep this order for world reads.
        for (int i = 0; i < mask.length; i++) {
            if (!mask[i] && !(lavaShell && adjacent(mask, i))) continue;
            if (block.test(i / 128, i % 8, i / 8 % 16)) return false;
        }
        return true;
    }

    private static boolean adjacent(boolean[] mask, int i) {
        // Each move needs only its own axis checked. Never wrap a column or a slice.
        return (i >= 128 && mask[i - 128]) || (i < mask.length - 128 && mask[i + 128])
                || (i % 8 > 0 && mask[i - 1]) || (i % 8 < 7 && mask[i + 1])
                || (i / 8 % 16 > 0 && mask[i - 8]) || (i / 8 % 16 < 15 && mask[i + 8]);
    }
}
