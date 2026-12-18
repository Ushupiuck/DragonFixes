package cc.unilock.dragonfixes.compat.battletowers;

/** Original six-stage spectacle, bounded by the actual generated floors. */
public final class TowerCollapsePlan {
    public static final int INITIAL_TICKS = 300;
    public static final int FLOOR_TICKS = 100;
    public static final int MAX_STAGES = 6;
    public static final int STEP = 7;

    public enum Part { NONE, WALL, FLOOR, STAIRS }

    /** Geometry only. Never query the world for a position outside the tower. */
    public static Part cleanupPart(int dx, int dz, int relativeY) {
        if (dx >= -4 && dx <= 3) {
            if (dz == -6) return Part.STAIRS;
            if (dz >= -4 && dz <= 4 && relativeY == -1) return Part.FLOOR;
            if (relativeY == 0 && dz == 3 && (dx == 0 || dx == -1)) return Part.FLOOR;
        }
        boolean wall;
        switch (dz) {
            case -7: case 5: wall = dx >= -4 && dx <= 3; break;
            case -6: case -5: case 4: wall = dx == -5 || dx == 4; break;
            case -4: case -3: case 2: case 3: wall = dx == -6 || dx == 5; break;
            case -2: case -1: case 0: case 1: wall = dx == -7 || dx == 6; break;
            case 6: wall = dx >= -2 && dx <= 1; break;
            default: wall = false;
        }
        return wall ? Part.WALL : Part.NONE;
    }

    public final int bottom;
    public final int top;
    public final boolean underground;

    public TowerCollapsePlan(int bottom, int top, boolean underground) {
        if (bottom < 0 || top < bottom || (top - bottom) % STEP != 0) {
            throw new IllegalArgumentException("Invalid tower floor bounds");
        }
        this.bottom = bottom;
        this.top = top;
        this.underground = underground;
    }

    public static TowerCollapsePlan generated(int surface, boolean underground) {
        int start = underground ? Math.max(surface - 70, 15) : surface - 6;
        int limit = underground ? surface + 7 : 120;
        if (start + 6 < 0 || start >= limit) return null;
        int floors = (limit - start + STEP - 1) / STEP;
        return new TowerCollapsePlan(start + 6, start + 6 + (floors - 1) * STEP, underground);
    }

    public int stages() {
        return Math.min(MAX_STAGES, 1 + (top - bottom) / STEP);
    }

    public int y(int stage) {
        if (stage < 0 || stage >= stages()) throw new IllegalArgumentException("Invalid stage");
        return underground ? bottom + stage * STEP : top - stage * STEP;
    }

    public int delay(int stage) {
        return stage == 0 ? INITIAL_TICKS : FLOOR_TICKS;
    }

    // The first generated wall starts two blocks below its floor platform.
    public int cleanupMin(int stage) {
        return y(stage) == bottom ? Math.max(0, bottom - 2) : y(stage) - 1;
    }

    // Chest blocks are one block above each floor platform.
    public int cleanupMax(int stage) {
        return Math.min(top + 1, y(stage) + STEP - 2);
    }
}
