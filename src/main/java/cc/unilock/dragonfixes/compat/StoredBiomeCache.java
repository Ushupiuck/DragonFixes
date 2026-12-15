package cc.unilock.dragonfixes.compat;

import java.util.LinkedHashMap;
import java.util.Map;

/** Bounded, loader-owned cache of immutable biome snapshots from completed saves. */
public final class StoredBiomeCache {

    static final int LIMIT = 256;
    private long revision = Long.MIN_VALUE;
    private Map<Long, char[]> entries;

    private boolean advance(long current) {
        if (current < revision) return false;
        if (current != revision) {
            revision = current;
            if (entries != null) entries.clear();
        }
        return true;
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xffffffffL);
    }

    synchronized char[] get(long current, int cx, int cz) {
        if (!advance(current) || entries == null) return null;
        return entries.get(key(cx, cz));
    }

    synchronized void put(long current, int cx, int cz, char[] biomes) {
        if (biomes == null || biomes.length != 256 || !advance(current)) return;
        if (entries == null) entries = new LinkedHashMap<>(32, 0.75f, true);
        entries.put(key(cx, cz), biomes);
        if (entries.size() > LIMIT) entries.remove(entries.keySet().iterator().next());
    }
}
