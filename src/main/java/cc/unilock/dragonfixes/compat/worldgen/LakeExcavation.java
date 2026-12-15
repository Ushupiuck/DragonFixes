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
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = 0; y < 8; y++) {
                    if ((at(mask, x, y, z) || (lavaShell && adjacent(mask, x, y, z)))
                            && block.test(x, y, z)) return false;
                }
            }
        }
        return true;
    }

    private static boolean at(boolean[] mask, int x, int y, int z) {
        return x >= 0 && x < 16 && z >= 0 && z < 16 && y >= 0 && y < 8
                && mask[(x * 16 + z) * 8 + y];
    }

    private static boolean adjacent(boolean[] mask, int x, int y, int z) {
        return at(mask, x - 1, y, z) || at(mask, x + 1, y, z)
                || at(mask, x, y - 1, z) || at(mask, x, y + 1, z)
                || at(mask, x, y, z - 1) || at(mask, x, y, z + 1);
    }
}
