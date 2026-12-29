package cc.unilock.dragonfixes.compat.battletowers;

/** Conservative bounds of the 1.7.10 Battle Towers generator, including its foundations. */
public final class TowerPlacement {
    public static final int PROTECTED = 1;
    public static final int FOUNDATION_STOP = 2;

    @FunctionalInterface
    public interface Terrain {
        int flags(int x, int y, int z);
    }

    private TowerPlacement() {}

    public static boolean isClear(int x, int surface, int z, boolean underground, int height, Terrain terrain) {
        int start = underground ? Math.max(surface - 70, 15) : surface - 6;
        int maximum = underground ? surface + 7 : 120;
        if (start >= maximum) return true;
        int floors = (maximum - start + 6) / 7;
        // Chest at builderHeight + 7, even on the last floor. Lights start at +2.
        int low = Math.max(0, start + 2);
        int high = Math.min(height - 1, start + floors * 7);
        int foundationTop = Math.min(height - 1, start + 3);
        for (int dx = -7; dx <= 6; dx++) {
            for (int dz = -7; dz <= 6; dz++) {
                boolean grounded = false;
                for (int y = low; y <= high; y++) {
                    int flags = terrain.flags(x + dx, y, z + dz);
                    if ((flags & PROTECTED) != 0) return false;
                    if (y <= foundationTop && (flags & FOUNDATION_STOP) != 0) grounded = true;
                }
                // The top two foundation cells were already checked with the first floor.
                if (grounded) continue;
                for (int y = Math.min(foundationTop, low - 1); y > 0; y--) {
                    int flags = terrain.flags(x + dx, y, z + dz);
                    if ((flags & PROTECTED) != 0) return false;
                    if ((flags & FOUNDATION_STOP) != 0) break;
                }
            }
        }
        return true;
    }
}
