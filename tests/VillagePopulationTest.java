import cc.unilock.dragonfixes.compat.worldgen.VillagePopulation;

public final class VillagePopulationTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        VillagePopulation state = new VillagePopulation();
        check(!state.overlaps(8, 8, 23, 23), "unknown population");
        state.record(0, 0, true);
        check(state.overlaps(8, 8, 23, 23), "village placed");
        check(state.overlaps(0, 0, 8, 8), "overlapping shifted window");
        check(!state.overlaps(0, 0, 7, 7), "outside shifted window");
        check(!state.overlaps(24, 8, 40, 23), "adjacent window");
        state.record(0, 0, false);
        check(!state.overlaps(8, 8, 23, 23), "no village placed");
        state.record(-1, -1, true);
        check(state.overlaps(-8, -8, 7, 7), "negative chunk");
        check(!state.overlaps(-24, -24, -9, -9), "negative boundary");
        check(!new VillagePopulation().overlaps(-8, -8, 7, 7), "separate world");
        for (int i = 0; i < 1024; i++) state.record(i, 2, true);
        check(!state.overlaps(-8, -8, 7, 7), "bounded recent cache");
        check(state.overlaps(8, 40, 23, 55), "new record");
        System.out.println("Village population results, offsets, boundaries and bounded retention passed");
    }
}
