import cc.unilock.dragonfixes.compat.worldgen.VillageFootprints;

import java.util.Random;

public final class VillageFootprintsTest {
    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }

    private static int[] bounds(int x, int z, int maxX, int maxZ) {
        return new int[] {x, 64, z, maxX, 80, maxZ};
    }

    public static void main(String[] args) {
        VillageFootprints index = new VillageFootprints();
        index.update("[0,0]", true, bounds(-130, -130, 255, 255));
        check(index.overlaps(200, 200, 215, 215), "large RTG village far from center");
        check(index.overlaps(-140, -140, -130, -130), "lake clips negative boundary");
        check(!index.overlaps(-140, -140, -131, -131), "separate footprints");
        check(!index.overlaps(256, 256, 270, 270), "outside village");
        index.update("[0,0]", true, bounds(300, 300, 400, 400));
        check(!index.overlaps(200, 200, 215, 215), "old bounds removed");
        check(index.overlaps(300, 300, 315, 315), "new bounds indexed");
        index.update("[0,0]", false, bounds(300, 300, 400, 400));
        check(!index.overlaps(300, 300, 315, 315), "invalid start ignored");
        index.update("malformed", true, new int[] {1, 2});
        check(!index.overlaps(1, 1, 2, 2), "malformed data ignored");
        index.update("huge", true, bounds(-500000, -500000, 500000, 500000));
        check(index.overlaps(-100000, 200000, -99984, 200016), "oversized fallback");
        index.update("huge", false, null);
        check(!index.overlaps(-100000, 200000, -99984, 200016), "oversized removal");

        Random random = new Random(90210);
        int[][] villages = new int[250][];
        for (int i = 0; i < villages.length; i++) {
            int x = random.nextInt(8192) - 4096;
            int z = random.nextInt(8192) - 4096;
            villages[i] = bounds(x, z, x + random.nextInt(512), z + random.nextInt(512));
            index.update(Integer.toString(i), true, villages[i]);
        }
        for (int i = 0; i < 20000; i++) {
            int x = random.nextInt(10000) - 5000;
            int z = random.nextInt(10000) - 5000;
            boolean expected = false;
            for (int[] village : villages) {
                if (x <= village[3] && x + 19 >= village[0] && z <= village[5] && z + 19 >= village[2]) {
                    expected = true;
                    break;
                }
            }
            check(index.overlaps(x, z, x + 19, z + 19) == expected, "indexed overlap parity");
        }
        System.out.println("Village footprint edge, update, oversized and 20,000 randomized overlap checks passed");
    }
}
