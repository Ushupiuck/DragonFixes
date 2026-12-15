import cc.unilock.dragonfixes.compat.battletowers.TowerPentagons;
import cc.unilock.dragonfixes.compat.battletowers.TowerRetryQueue;
import java.util.HashSet;
import java.util.Set;

public final class TowerPentagonsTest {
    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        TowerPentagons layout = new TowerPentagons(12345, 0);
        TowerPentagons same = new TowerPentagons(12345, 0);
        TowerPentagons other = new TowerPentagons(12346, 0);
        Set<Long> expected = new HashSet<>();
        for (int ring = 1; ring <= 40; ring++) {
            for (int side = 0; side < 5; side++) {
                for (int slot = 0; slot < ring; slot++) {
                    int[] p = layout.candidate(ring, side, slot);
                    // Oppositely oriented rings may cross; a shared chunk is one candidate.
                    expected.add(TowerPentagons.key(p[0], p[1]));
                    check(layout.isPrimary(p[0], p[1]), "inverse lookup");
                    check(same.isPrimary(p[0], p[1]), "seed repeatability");
                    int[] retry = layout.retry(p[0], p[1]);
                    double distance = Math.hypot(retry[0] - p[0], retry[1] - p[1]);
                    check(distance >= 9.3 && distance <= 10.7, "ten-chunk retry");
                    // Production refuses retries that land on another primary.
                }
            }
        }
        int[] first = layout.candidate(1, 0, 0);
        check(!other.isPrimary(first[0], first[1]), "world seed rotation");
        int[] second = layout.candidate(2, 0, 0);
        int[] third = layout.candidate(3, 0, 0);
        check(Math.abs((second[0] + 0.5) + 2 * (first[0] + 0.5)) <= 1.5
                && Math.abs((second[1] + 0.5) + 2 * (first[1] + 0.5)) <= 1.5, "even ring inverted");
        check(Math.abs((third[0] + 0.5) - 3 * (first[0] + 0.5)) <= 2
                && Math.abs((third[1] + 0.5) - 3 * (first[1] + 0.5)) <= 2, "odd ring restored");
        check(!layout.isPrimary(0, 0), "no spawn tower");
        for (int x = -512; x <= 512; x++) {
            for (int z = -512; z <= 512; z++) {
                check(layout.isPrimary(x, z) == expected.contains(TowerPentagons.key(x, z)), "lookup parity");
            }
        }
        for (int side = 0; side < 5; side++) {
            for (int ring = 30000; ring <= 30001; ring++) {
                int[] p = layout.candidate(ring, side, 12345);
                check(layout.isPrimary(p[0], p[1]), "far-world constant-time lookup");
            }
        }
        TowerRetryQueue queue = new TowerRetryQueue();
        check(queue.offer(-17, 44), "defer");
        check(!queue.offer(-17, 44), "deduplicate");
        check(queue.snapshot().length == 1, "persist pending");
        check(!queue.consume(-17, 43), "wrong destination");
        check(queue.consume(-17, 44), "one retry");
        check(!queue.consume(-17, 44), "no repeat");
        System.out.println("Pentagonal placement and one-shot retry checks passed");
    }
}
