import cc.unilock.dragonfixes.compat.battletowers.TowerPentagons;
import cc.unilock.dragonfixes.compat.battletowers.TowerRetryQueue;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class TowerPentagonsTest {
    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }

    private static boolean near(long a, long b) {
        long dx = 16L * ((int) (a >> 32) - (long) (int) (b >> 32));
        long dz = 16L * ((int) a - (long) (int) b);
        return dx * dx + dz * dz < 600L * 600;
    }

    private static boolean accepted(TowerPentagons layout, long p) {
        return layout.isPrimary((int) (p >> 32), (int) p);
    }

    public static void main(String[] args) {
        TowerPentagons layout = new TowerPentagons(12345, 0);
        TowerPentagons same = new TowerPentagons(12345, 0);
        Set<Long> raw = new HashSet<>();
        check(TowerPentagons.sides(1) == 5 && TowerPentagons.sides(2) == 8
                && TowerPentagons.sides(3) == 5, "alternating shapes");
        for (int ring = 1; ring <= 50; ring++) {
            for (int side = 0; side < TowerPentagons.sides(ring); side++) {
                for (int slot = 0; slot < TowerPentagons.slotsPerSide(ring); slot++) {
                    int[] p = layout.candidate(ring, side, slot);
                    raw.add(TowerPentagons.key(p[0], p[1]));
                    check(layout.isRawPrimary(p[0], p[1]), "inverse lookup");
                    int[] retry = layout.retry(p[0], p[1]);
                    double d = Math.hypot(retry[0] - p[0], retry[1] - p[1]);
                    check(d >= 9.3 && d <= 10.7, "ten-chunk retry");
                }
            }
        }
        List<Long> candidates = new ArrayList<>(raw);
        Collections.sort(candidates);
        Set<Long> accepted = new HashSet<>();
        for (long p : candidates) if (accepted(layout, p)) accepted.add(p);
        check(accepted.size() > raw.size() / 2 && accepted.size() < raw.size(), "useful conflict filtering");
        List<Long> list = new ArrayList<>(accepted);
        for (int i = 0; i < list.size(); i++) {
            for (int j = i + 1; j < list.size(); j++) check(!near(list.get(i), list.get(j)), "minimum spacing");
        }
        for (long p : candidates) {
            if (accepted.contains(p) || Math.hypot((int) (p >> 32), (int) p) > 1800) continue;
            boolean blocked = false;
            for (long a : accepted) if (near(p, a)) { blocked = true; break; }
            check(blocked, "only accepted candidates reject others");
        }
        Collections.shuffle(candidates, new Random(90210));
        for (long p : candidates) check(accepted(same, p) == accepted.contains(p), "query-order independence");
        for (int x = -512; x <= 512; x++) {
            for (int z = -512; z <= 512; z++) {
                check(layout.isRawPrimary(x, z) == raw.contains(TowerPentagons.key(x, z)), "lookup parity");
            }
        }
        for (int ring = 30000; ring <= 30001; ring++) {
            for (int side = 0; side < TowerPentagons.sides(ring); side++) {
                int[] p = layout.candidate(ring, side, 12345);
                check(layout.isRawPrimary(p[0], p[1]), "far-world lookup");
                check(layout.isPrimary(p[0], p[1]) == same.isPrimary(p[0], p[1]), "far-world acceptance");
            }
        }
        int retries = 0;
        for (long p : accepted) {
            int sx = (int) (p >> 32);
            int sz = (int) p;
            int[] retry = layout.retry(sx, sz);
            if (!layout.retryClear(sx, sz, retry[0], retry[1])) continue;
            retries++;
            long target = TowerPentagons.key(retry[0], retry[1]);
            for (long a : accepted) if (a != p) check(!near(a, target), "retry respects other primaries");
        }
        // Golden counts from daily 896 before pruning distant polygon edges.
        check(raw.size() == 6396 && accepted.size() == 4026 && retries == 3257, "seeded placement parity");
        int skipped = 0;
        int kept = 0;
        for (long p : accepted) {
            int sx = (int) (p >> 32);
            int sz = (int) p;
            check(!layout.skipPlacement(sx, sz, 0), "zero percent never skips");
            check(layout.skipPlacement(sx, sz, 100), "100 percent always skips");
            boolean skip = layout.skipPlacement(sx, sz, 30);
            check(skip == same.skipPlacement(sx, sz, 30), "skip repeatability");
            check(layout.isPrimary(sx, sz), "final skip does not change candidate spacing");
            if (skip) skipped++;
            else kept++;
        }
        check(skipped > accepted.size() * 0.27 && skipped < accepted.size() * 0.33, "30 percent skip rate");
        check(kept > 0, "valid towers still spawn");
        // A completely empty inner ring is possible, with no minimum quota.
        boolean emptyFirstRing = false;
        for (long seed = 0; seed < 4096 && !emptyFirstRing; seed++) {
            TowerPentagons sample = new TowerPentagons(seed, 0);
            emptyFirstRing = true;
            for (int side = 0; side < 5; side++) {
                int[] p = sample.candidate(1, side, 0);
                if (!sample.skipPlacement(p[0], p[1], 30)) {
                    emptyFirstRing = false;
                    break;
                }
            }
        }
        check(emptyFirstRing, "no guaranteed first-ring tower");
        TowerRetryQueue queue = new TowerRetryQueue();
        check(queue.offer(-17, 44), "defer");
        check(!queue.offer(-17, 44), "deduplicate");
        check(queue.snapshot().length == 1, "persist pending");
        check(queue.consume(-17, 44) && !queue.consume(-17, 44), "one retry");
        System.out.println("Alternating polygon checks: " + accepted.size() + "/" + raw.size()
                + " candidates accepted; " + retries + " spacing-safe retries.");
    }
}
