import cc.unilock.dragonfixes.compat.battletowers.TowerCollapsePlan;

public final class TowerCollapsePlanTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) {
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
