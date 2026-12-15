package cc.unilock.dragonfixes.compat.worldgen;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Per-structure-data spatial index. Village height is deliberately ignored. */
public final class VillageFootprints {
    private static final int CELL_SHIFT = 7;
    private static final int MAX_CELLS = 4096;
    private final Map<String, Box> villages = new HashMap<>();
    private final Map<Long, Set<Box>> cells = new HashMap<>();
    private final Set<Box> oversized = new HashSet<>();

    public synchronized void update(String key, boolean valid, int[] bb) {
        Box previous = villages.get(key);
        boolean usable = valid && bb != null && bb.length == 6 && bb[0] <= bb[3] && bb[2] <= bb[5];
        Box next = usable ? new Box(bb[0], bb[2], bb[3], bb[5]) : null;
        if (previous != null && next != null && Arrays.equals(previous.bounds, next.bounds)) return;
        if (previous != null) {
            villages.remove(key);
            index(previous, false);
        }
        if (next != null) {
            villages.put(key, next);
            index(next, true);
        }
    }

    public synchronized boolean overlaps(int minX, int minZ, int maxX, int maxZ) {
        if (minX > maxX || minZ > maxZ) return false;
        int x0 = minX >> CELL_SHIFT;
        int z0 = minZ >> CELL_SHIFT;
        int x1 = maxX >> CELL_SHIFT;
        int z1 = maxZ >> CELL_SHIFT;
        if (cellCount(x0, z0, x1, z1) > MAX_CELLS) {
            return intersects(villages.values(), minX, minZ, maxX, maxZ);
        }
        if (intersects(oversized, minX, minZ, maxX, maxZ)) return true;
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                Set<Box> boxes = cells.get(cellKey(x, z));
                if (boxes != null && intersects(boxes, minX, minZ, maxX, maxZ)) return true;
            }
        }
        return false;
    }

    private static boolean intersects(Iterable<Box> boxes, int minX, int minZ, int maxX, int maxZ) {
        for (Box box : boxes) {
            int[] b = box.bounds;
            if (minX <= b[2] && maxX >= b[0] && minZ <= b[3] && maxZ >= b[1]) return true;
        }
        return false;
    }

    private void index(Box box, boolean add) {
        int[] b = box.bounds;
        int x0 = b[0] >> CELL_SHIFT;
        int z0 = b[1] >> CELL_SHIFT;
        int x1 = b[2] >> CELL_SHIFT;
        int z1 = b[3] >> CELL_SHIFT;
        if (cellCount(x0, z0, x1, z1) > MAX_CELLS) {
            if (add) oversized.add(box);
            else oversized.remove(box);
            return;
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                long key = cellKey(x, z);
                if (add) {
                    cells.computeIfAbsent(key, ignored -> new HashSet<>()).add(box);
                } else {
                    Set<Box> boxes = cells.get(key);
                    if (boxes != null) {
                        boxes.remove(box);
                        if (boxes.isEmpty()) cells.remove(key);
                    }
                }
            }
        }
    }

    private static long cellCount(int x0, int z0, int x1, int z1) {
        return ((long) x1 - x0 + 1) * ((long) z1 - z0 + 1);
    }

    private static long cellKey(int x, int z) {
        return ((long) x << 32) | (z & 0xffffffffL);
    }

    private static final class Box {
        final int[] bounds;

        Box(int minX, int minZ, int maxX, int maxZ) {
            bounds = new int[] {minX, minZ, maxX, maxZ};
        }
    }
}
