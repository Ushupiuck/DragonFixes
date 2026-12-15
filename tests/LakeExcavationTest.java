import cc.unilock.dragonfixes.compat.worldgen.LakeExcavation;

public final class LakeExcavationTest {
    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        boolean[] mask = new boolean[2048];
        mask[(6 * 16 + 7) * 8 + 3] = true;
        mask[(6 * 16 + 7) * 8 + 4] = true;
        check(!LakeExcavation.isClear(mask, false, (x, y, z) -> x == 6 && y == 3 && z == 7), "fluid overwrite");
        check(!LakeExcavation.isClear(mask, false, (x, y, z) -> x == 6 && y == 4 && z == 7), "air carve");
        check(LakeExcavation.isClear(mask, false, (x, y, z) -> x == 6 && y == 7 && z == 7), "structure above lake");
        check(LakeExcavation.isClear(mask, false, (x, y, z) -> x == 5 && y == 3 && z == 7), "unmodified neighboring block");
        check(!LakeExcavation.isClear(mask, true, (x, y, z) -> x == 5 && y == 3 && z == 7), "lava shell");
        check(LakeExcavation.isClear(mask, true, (x, y, z) -> x == 4 && y == 3 && z == 7), "beyond lava shell");
        check(!LakeExcavation.isClear(new boolean[2], false, (x, y, z) -> false), "malformed mask");
        System.out.println("Lake excavation and lava shell protection checks passed");
    }
}
