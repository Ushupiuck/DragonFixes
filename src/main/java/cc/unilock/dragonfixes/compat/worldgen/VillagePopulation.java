package cc.unilock.dragonfixes.compat.worldgen;

import java.util.LinkedHashMap;
import java.util.Map;

/** Bounded cache of real village placement results, scoped to one World. */
public final class VillagePopulation {
    private static final int MAX_RECENT = 1024;
    private final Map<Long, Boolean> recent = new LinkedHashMap<>();

    public synchronized void record(int chunkX, int chunkZ, boolean generated) {
        long key = key(chunkX, chunkZ);
        recent.remove(key);
        if (!generated) return;
        recent.put(key, Boolean.TRUE);
        if (recent.size() > MAX_RECENT) {
            recent.remove(recent.keySet().iterator().next());
        }
    }

    public synchronized boolean overlaps(int minX, int minZ, int maxX, int maxZ) {
        // Structure population writes the 16x16 window shifted by +8, not
        // the unshifted terrain chunk. Match vanilla StructureBoundingBox.
        int x0 = (minX - 8) >> 4;
        int z0 = (minZ - 8) >> 4;
        int x1 = (maxX - 8) >> 4;
        int z1 = (maxZ - 8) >> 4;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (recent.containsKey(key(x, z))) return true;
            }
        }
        return false;
    }

    private static long key(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }
}
