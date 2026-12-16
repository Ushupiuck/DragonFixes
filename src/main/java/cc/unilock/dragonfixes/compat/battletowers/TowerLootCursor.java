package cc.unilock.dragonfixes.compat.battletowers;

/** Access to the optional Battle Towers manager without a compile-time dependency. */
public interface TowerLootCursor {
    void dragonfixes$beginLootAttempt(int attempt);
}
