import cc.unilock.dragonfixes.compat.client.CrystalColumn;

import static cc.unilock.dragonfixes.compat.client.CrystalColumn.*;

public final class CrystalColumnTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static int flags(int[] blocks, int y) {
        return CrystalColumn.resolve(y, offset -> {
            int index = y + offset;
            if (index < 0 || index > 255) throw new AssertionError("out-of-world query");
            return index < blocks.length ? blocks[index] : 0;
        });
    }

    private static void expect(int[] blocks, int y, int expected) {
        int actual = flags(blocks, y);
        check(actual == expected, "y=" + y + ": expected " + expected + ", got " + actual);
    }

    private static void seamless(int[] blocks, int bottom, int top) {
        for (int y = bottom; y < top; y++) {
            int a = flags(blocks, y);
            int b = flags(blocks, y + 1);
            // A base always reaches its block face. A tip does only if extended.
            boolean lowerReaches = (a & FLIP) != 0 || (a & EXTEND_TIP) != 0;
            boolean upperReaches = (b & FLIP) == 0 || (b & EXTEND_TIP) != 0;
            check(lowerReaches && upperReaches, "gap at " + y);
        }
    }

    public static void main(String[] args) {
        int c = CAVE_CRYSTAL;
        int s = SUPPORT;
        expect(new int[] {s, c, 0}, 1, 0);
        expect(new int[] {0, c, s}, 1, FLIP);
        expect(new int[] {s, c, s}, 1, 0);
        expect(new int[] {0, c, 0}, 1, 0);

        int[] upright = {s, c, c, c, 0};
        expect(upright, 1, EXTEND_TIP);
        expect(upright, 2, EXTEND_TIP | JOIN_BASE);
        expect(upright, 3, JOIN_BASE);
        seamless(upright, 1, 3);

        int[] hanging = {0, c, c, c, s};
        expect(hanging, 1, FLIP | JOIN_BASE);
        expect(hanging, 2, FLIP | EXTEND_TIP | JOIN_BASE);
        expect(hanging, 3, FLIP | EXTEND_TIP);
        seamless(hanging, 1, 3);

        for (int length = 2; length <= 254; length++) {
            int[] joined = new int[length + 2];
            joined[0] = joined[length + 1] = s;
            java.util.Arrays.fill(joined, 1, length + 1, c);
            seamless(joined, 1, length);
            for (int y = 1; y <= length; y++) {
                int f = flags(joined, y);
                check(((f & FLIP) != 0) == (y > length + 1 - y), "nearest support");
            }
        }

        int[] floating = {0, c, c, 0};
        expect(floating, 1, EXTEND_TIP);
        expect(floating, 2, JOIN_BASE);
        seamless(floating, 1, 2);
        expect(new int[] {OTHER_CRYSTAL, c, 0}, 1, JOIN_BASE);
        expect(new int[] {OTHER_CRYSTAL, c, s}, 1, FLIP);
        int[] full = new int[256];
        java.util.Arrays.fill(full, c);
        expect(full, 0, EXTEND_TIP);
        expect(full, 255, JOIN_BASE);
        seamless(full, 0, 255);
        System.out.println("Crystal column orientation and mesh joins passed");
    }
}
