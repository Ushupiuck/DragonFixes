package cc.unilock.dragonfixes.compat.battletowers;

/** Implemented on the optional Battle Towers golem by a late mixin. */
public interface TowerCollapseAnchor {
    void dragonfixes$recordTower(int x, int z, TowerCollapsePlan plan, int type);
}
