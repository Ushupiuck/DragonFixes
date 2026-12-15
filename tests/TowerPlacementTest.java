import cc.unilock.dragonfixes.compat.battletowers.TowerPlacement;

public final class TowerPlacementTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static boolean clear(boolean underground, int px, int py, int pz, int ground) {
        return TowerPlacement.isClear(0, 64, 0, underground, 256, (x, y, z) -> {
            if (x == px && y == py && z == pz) return TowerPlacement.PROTECTED;
            return y <= ground ? TowerPlacement.FOUNDATION_STOP : 0;
        });
    }

    public static void main(String[] args) {
        check(clear(false, 100, 65, 100, 60), "ordinary surface site");
        check(!clear(false, -7, 65, 0, 60), "pylon at outside wall");
        check(!clear(false, 6, 91, 6, 60), "elevated structure");
        check(!clear(false, 0, 121, 3, 60), "last chest height");
        check(clear(false, 7, 65, 0, 60), "adjacent non-overlapping site");
        check(clear(false, 0, 20, 0, 60), "unrelated deep structure");
        check(!clear(false, 0, 50, 0, 40), "foundation intersects structure");
        check(!clear(true, 0, 30, 0, 60), "underground structure");
        check(!clear(true, 0, 72, 0, 60), "underground final chest height");
        check(clear(true, 0, 90, 0, 60), "above underground tower");
        System.out.println("Battle Towers placement bounds and foundation checks passed");
    }
}
