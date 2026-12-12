package cc.unilock.dragonfixes.compat.am2;

import net.minecraft.entity.EntityCreature;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/** Temporary, server-side steering for ground creatures stranded in Etherium. */
public final class EtheriumEscape {
    private static final int SEARCH_RADIUS = 8;
    private static final int RETRY_TICKS = 20;
    private static final double DIAGONAL = Math.sqrt(0.5D);
    private static final double[] DX = {1, DIAGONAL, 0, -DIAGONAL, -1, -DIAGONAL, 0, DIAGONAL};
    private static final double[] DZ = {0, DIAGONAL, 1, DIAGONAL, 0, -DIAGONAL, -1, -DIAGONAL};

    private int nextSearch;
    private int direction = -1;
    private boolean shore;
    private double targetX;
    private double targetZ;

    public boolean steer(EntityCreature mob) {
        if (mob.ticksExisted >= nextSearch) {
            search(mob);
            nextSearch = mob.ticksExisted + RETRY_TICKS;
        }
        if (direction < 0) return false;

        double dx = shore ? targetX - mob.posX : DX[direction];
        double dz = shore ? targetZ - mob.posZ : DZ[direction];
        if (dx * dx + dz * dz < 0.04D) {
            // Continue across the lip instead of stopping with feet in the fluid.
            dx = DX[direction];
            dz = DZ[direction];
        }
        mob.rotationYaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
        return true;
    }

    private void search(EntityCreature mob) {
        World world = mob.worldObj;
        AxisAlignedBB body = mob.boundingBox;
        // Maintain a useful heading across retries in large pools, but turn
        // away from a blocked direction instead of pushing the same wall.
        int start = direction >= 0 && !mob.isCollidedHorizontally
                ? direction : mob.getRNG().nextInt(8);
        int open = 0xff;
        int best = -1;
        int bestDistance = 0;
        shore = false;
        direction = -1;

        // Probe rings in increasing distance; never ask the pathfinder to
        // navigate a material it does not recognize as swimmable.
        double level = MathHelper.floor_double(body.minY) + 1.0D;
        for (int distance = 1; distance <= SEARCH_RADIUS && open != 0; distance++) {
            for (int i = 0; i < 8; i++) {
                int d = (start + i) & 7;
                if ((open & (1 << d)) == 0) continue;
                double x = DX[d] * distance;
                double z = DZ[d] * distance;
                AxisAlignedBB probe = body.getOffsetBoundingBox(x, level - body.minY, z);
                if (!loaded(world, probe) || !world.getCollidingBoundingBoxes(mob, probe).isEmpty()) {
                    open &= ~(1 << d);
                    continue;
                }

                if (distance > bestDistance) {
                    best = d;
                    bestDistance = distance;
                }

                int bx = MathHelper.floor_double(mob.posX + x);
                int bz = MathHelper.floor_double(mob.posZ + z);
                int by = MathHelper.floor_double(level) - 1;
                if (World.doesBlockHaveSolidTopSurface(world, bx, by, bz)
                        && !world.isAnyLiquid(probe)
                        && !EtheriumCompat.containsEtherium(world, probe)) {
                    direction = d;
                    shore = true;
                    targetX = mob.posX + x;
                    targetZ = mob.posZ + z;
                    return;
                }
            }
        }
        // Large/deep pools: swim in a clear direction and search again later.
        direction = best;
    }

    private static boolean loaded(World world, AxisAlignedBB box) {
        // Collision collection inspects blocks just outside the queried box.
        return world.checkChunksExist(MathHelper.floor_double(box.minX) - 1,
                MathHelper.floor_double(box.minY) - 1, MathHelper.floor_double(box.minZ) - 1,
                MathHelper.floor_double(box.maxX) + 1, MathHelper.floor_double(box.maxY) + 1,
                MathHelper.floor_double(box.maxZ) + 1);
    }

    public boolean hasShore() {
        return shore;
    }
}
