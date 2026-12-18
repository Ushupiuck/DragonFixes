import cc.unilock.dragonfixes.compat.battletowers.TowerCollapsePlan;
import cc.unilock.dragonfixes.compat.battletowers.TowerCollapsePlan.Part;

public final class TowerCollapsePlanTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        // Original wall spans, indexed by z + 7. End caps are filled across the span.
        int[] left = {-4, -5, -5, -6, -6, -7, -7, -7, -7, -6, -6, -5, -4, -2};
        int reads = 0;
        for (int z = -7; z <= 6; z++) {
            int lo = left[z + 7], hi = -lo - 1;
            for (int x = -7; x <= 6; x++) {
                boolean wall = z == -7 || z >= 5 ? x >= lo && x <= hi : x == lo || x == hi;
                for (int dy = -2; dy <= 5; dy++) {
                    Part expected = wall ? Part.WALL : Part.NONE;
                    if (x >= -4 && x <= 3 && z == -6) expected = Part.STAIRS;
                    if (x >= -4 && x <= 3 && Math.abs(z) <= 4 && dy == -1) expected = Part.FLOOR;
                    if ((x == -1 || x == 0) && z == 3 && dy == 0) expected = Part.FLOOR;
                    check(TowerCollapsePlan.cleanupPart(x, z, dy) == expected, "cleanup shape");
                    if (expected != Part.NONE) reads++;
                }
            }
        }
        check(reads == 474, "full-height cleanup query count");
        for (int surface = 16; surface <= 125; surface++) {
            for (boolean underground : new boolean[] {false, true}) {
                TowerCollapsePlan plan = TowerCollapsePlan.generated(surface, underground);
                if (plan == null) continue;
                check(plan.stages() >= 1 && plan.stages() <= 6, "stage cap");
                check(plan.y(0) == (underground ? plan.bottom : plan.top), "boss origin");
                check(plan.delay(0) == 300, "warning delay");
                for (int stage = 0; stage < plan.stages(); stage++) {
                    int y = plan.y(stage);
                    check(y >= plan.bottom && y <= plan.top, "inside tower");
                    check(plan.cleanupMin(stage) >= plan.bottom - 2, "foundation bound");
                    check(plan.cleanupMax(stage) <= plan.top + 1, "roof bound");
                    if (stage > 0) {
                        check(y - plan.y(stage - 1) == (underground ? 7 : -7), "direction");
                        check(plan.delay(stage) == 100, "floor delay");
                    }
                }
            }
        }
        TowerCollapsePlan shortTower = TowerCollapsePlan.generated(119, false);
        check(shortTower.stages() == 1, "one-floor tower");
        TowerCollapsePlan low = new TowerCollapsePlan(15, 29, false);
        check(low.stages() == 3 && low.y(2) == 15, "no arbitrary y=70 cutoff");
        System.out.println("Tower demolition bounds, direction and tick timing passed");
    }
}
