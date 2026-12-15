package cc.unilock.dragonfixes.compat.battletowers;

import java.util.LinkedHashSet;
import java.util.Set;

/** Single-use pending destinations. A failed retry never becomes a new source. */
public final class TowerRetryQueue {
    private static final int MAX_PENDING = 4096;
    private final Set<Long> pending = new LinkedHashSet<>();

    public synchronized boolean offer(int x, int z) {
        return pending.size() < MAX_PENDING && pending.add(TowerPentagons.key(x, z));
    }

    public synchronized boolean consume(int x, int z) {
        return pending.remove(TowerPentagons.key(x, z));
    }

    public synchronized long[] snapshot() {
        long[] result = new long[pending.size()];
        int index = 0;
        for (Long key : pending) result[index++] = key;
        return result;
    }

    public synchronized void clear() {
        pending.clear();
    }
}
