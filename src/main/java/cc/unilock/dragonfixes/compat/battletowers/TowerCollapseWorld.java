package cc.unilock.dragonfixes.compat.battletowers;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;

/** Server-owned, dimension-local collapse progress. No client classes or mandatory Battle Towers dependency. */
public final class TowerCollapseWorld extends WorldSavedData {
    private static final String NAME = "DragonFixesTowerCollapses";
    private static final String CORE = "atomicstryker.battletowers.common.AS_BattleTowersCore";
    private static final String[] PARTICLES = {"explode", "smoke", "lava", "largesmoke"};
    private static boolean registered;
    private final List<Collapse> active = new ArrayList<>();

    public TowerCollapseWorld(String name) {
        super(name);
    }

    public static void register() {
        if (registered || !DragonFixesConfig.fixBattleTowerDemolition || !Loader.isModLoaded("BattleTowers")) return;
        registered = true;
        FMLCommonHandler.instance().bus().register(new Events());
    }

    private static TowerCollapseWorld data(World world, boolean create) {
        if (world.perWorldStorage == null) return null;
        TowerCollapseWorld data = (TowerCollapseWorld) world.perWorldStorage.loadData(TowerCollapseWorld.class, NAME);
        if (data == null && create) {
            data = new TowerCollapseWorld(NAME);
            world.perWorldStorage.setData(NAME, data);
        }
        return data;
    }

    public static boolean start(World world, int x, int z, TowerCollapsePlan plan, int type, Entity killer) {
        if (!(world instanceof WorldServer) || plan == null || world.isRemote
                || plan.top + 1 >= world.getActualHeight()) return false;
        final boolean clearSpawners;
        try {
            Class<?> core = Class.forName(CORE);
            Object instance = core.getField("instance").get(null);
            // Disabled means handled: never fall through to a second destruction path.
            if (core.getField("towerDestroyerEnabled").getInt(instance) == 0) return true;
            clearSpawners = core.getField("towerFallDestroysMobSpawners").getBoolean(instance);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            DragonFixes.LOGGER.warn("Battle Towers demolition: unable to read native settings", e);
            return false;
        }
        TowerCollapseWorld data = data(world, true);
        if (data == null) return false;
        for (Collapse c : data.active) {
            if (c.x == x && c.z == z && c.plan.bottom == plan.bottom && c.plan.top == plan.top) return true;
        }
        data.active.add(new Collapse(x, z, plan, type, clearSpawners, killer));
        data.markDirty();
        WorldServer server = (WorldServer) world;
        server.playSoundEffect(x + 0.5, plan.y(0), z + 0.5, "battletowers:towerbreakstart", 4F, 1F);
        MinecraftServer.getServer().getConfigurationManager().sendChatMsg(
                new ChatComponentText("A Battletower's Guardian has fallen! Without its power, the Tower will collapse..."));
        return true;
    }

    /** Older golems have only their native origin. Require recognizable floor and wall geometry. */
    public static TowerCollapsePlan infer(World world, int x, int bossY, int z) {
        if (!loaded(world, x, z, 8) || bossY < 2 || bossY + 1 >= world.getActualHeight()) return null;
        if (!recognizableFloor(world, x, bossY, z)) return null;
        int bottom = bossY;
        int top = bossY;
        while (bottom >= 9 && recognizableFloor(world, x, bottom - 7, z)) bottom -= 7;
        while (top + 8 < world.getActualHeight() && recognizableFloor(world, x, top + 7, z)) top += 7;
        // A boss belongs at one end of the tower, not in the middle of an arbitrary building.
        if (bottom != bossY && top != bossY) return null;
        return new TowerCollapsePlan(bottom, top, top > bossY);
    }

    public static int inferType(World world, int x, int y, int z) {
        Block wall = world.getBlock(x, y - 1, z - 7);
        if (wall == Blocks.cobblestone) return 1;
        if (wall == Blocks.mossy_cobblestone) return world.getBlock(x, y, z + 3) == Blocks.dirt ? 7 : 2;
        if (wall == Blocks.sandstone) return 3;
        if (wall == Blocks.ice) return 4;
        if (wall == Blocks.stone) return 5;
        if (wall == Blocks.netherrack) return 6;
        return 0;
    }

    private static boolean recognizableFloor(World world, int x, int y, int z) {
        Block a = world.getBlock(x, y, z + 3);
        Block b = world.getBlock(x - 1, y, z + 3);
        Block wall = world.getBlock(x, y - 1, z - 7);
        return a == b && (a == Blocks.double_stone_slab || a == Blocks.clay
                || a == Blocks.soul_sand || a == Blocks.dirt)
                && (wall == Blocks.cobblestone || wall == Blocks.mossy_cobblestone
                || wall == Blocks.sandstone || wall == Blocks.ice || wall == Blocks.stone
                || wall == Blocks.netherrack);
    }

    private static boolean loaded(World world, int x, int z, int radius) {
        for (int cx = (x - radius) >> 4; cx <= (x + radius) >> 4; cx++) {
            for (int cz = (z - radius) >> 4; cz <= (z + radius) >> 4; cz++) {
                if (!world.getChunkProvider().chunkExists(cx, cz)) return false;
            }
        }
        return true;
    }

    private void tick(WorldServer world) {
        for (Iterator<Collapse> it = active.iterator(); it.hasNext();) {
            Collapse c = it.next();
            // Explosion entity queries may reach beyond the tower. Never force-load unexplored chunks.
            if (!loaded(world, c.x, c.z, 24)) continue;
            int y = c.plan.y(c.stage);
            c.elapsed++;
            if (c.elapsed % 4 == 0) {
                for (int i = 0; i < 4; i++) {
                    double px = c.x - 7 + world.rand.nextDouble() * 14;
                    double pz = c.z - 7 + world.rand.nextDouble() * 14;
                    double py = y + world.rand.nextDouble() * 3;
                    world.func_147487_a(PARTICLES[world.rand.nextInt(PARTICLES.length)],
                            px, py, pz, 1, 0.15, 0.15, 0.15, 0.02);
                }
            }
            if (c.elapsed % 80 == 0) {
                world.playSoundEffect(c.x + 0.5, y, c.z + 0.5,
                        "battletowers:towercrumble", 4F, 0.85F + world.rand.nextFloat() * 0.3F);
            }
            if (c.elapsed >= c.plan.delay(c.stage)) {
                Entity source = c.killer != null && !c.killer.isDead && c.killer.worldObj == world ? c.killer : null;
                world.createExplosion(source, c.x + 0.5, y, c.z + 0.5, 10F, true);
                cleanUp(world, c);
                c.elapsed = 0;
                c.stage++;
                if (c.stage == c.plan.stages()) {
                    if (c.clearSpawners) clearSpawners(world, c);
                    it.remove();
                }
            }
            markDirty();
        }
    }

    private static void cleanUp(World world, Collapse c) {
        // Match the tower footprint and floor band. Unlike the original cuboid
        // wipe, do not erase arbitrary neighboring terrain, ores or player blocks.
        for (int dx = -7; dx <= 6; dx++) {
            for (int dz = -7; dz <= 6; dz++) {
                for (int y = Math.max(0, c.plan.cleanupMin(c.stage)); y <= c.plan.cleanupMax(c.stage); y++) {
                    int x = c.x + dx, z = c.z + dz;
                    Block block = world.getBlock(x, y, z);
                    if (isTowerMaterial(block, c.type, dx, dz, y, c.plan.y(c.stage))) {
                        world.setBlock(x, y, z, Blocks.air, 0, 3);
                    }
                }
            }
        }
    }

    private static boolean isTowerMaterial(Block block, int type, int dx, int dz, int y, int floorY) {
        // Only the generator's actual wall ring, not the enclosing square.
        boolean perimeter;
        switch (dz) {
            case -7: perimeter = dx >= -4 && dx <= 3; break;
            case -6: case -5: case 4: perimeter = dx == -5 || dx == 4; break;
            case -4: case -3: case 2: case 3: perimeter = dx == -6 || dx == 5; break;
            case -2: case -1: case 0: case 1: perimeter = dx == -7 || dx == 6; break;
            case 5: perimeter = dx >= -4 && dx <= 3; break;
            case 6: perimeter = dx >= -2 && dx <= 1; break;
            default: perimeter = false;
        }
        boolean floorInterior = dz >= -4 && dz <= 4 && dx >= -4 && dx <= 3;
        boolean floorMaterial = type == 4 ? block == Blocks.clay : type == 6 ? block == Blocks.soul_sand
                : type == 7 ? block == Blocks.dirt : block == Blocks.double_stone_slab;
        if (floorMaterial && floorInterior && (y == floorY - 1
                || (y == floorY && dz == 3 && (dx == 0 || dx == -1)))) return true;
        if (dz == -6 && dx >= -4 && dx <= 3
                && (block == Blocks.stone_stairs || block == Blocks.sandstone_stairs || block == Blocks.oak_stairs
                || block == Blocks.nether_brick_stairs || block == Blocks.jungle_stairs)) return true;
        if (!perimeter) return false;
        switch (type) {
            case 1: return block == Blocks.cobblestone;
            case 2: return block == Blocks.mossy_cobblestone;
            case 3: return block == Blocks.sandstone;
            case 4: return block == Blocks.ice;
            case 5: return block == Blocks.stone;
            case 6: return block == Blocks.netherrack;
            case 7: return block == Blocks.mossy_cobblestone;
            default: return false;
        }
    }

    private static void clearSpawners(World world, Collapse c) {
        for (int y = c.plan.bottom; y <= c.plan.top; y += 7) {
            for (int dx : new int[] {2, -3}) {
                int x = c.x + dx, z = c.z + 2;
                if (world.getBlock(x, y, z) == Blocks.mob_spawner) {
                    world.setBlock(x, y, z, Blocks.air, 0, 3);
                }
            }
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        active.clear();
        NBTTagList list = nbt.getTagList("Collapses", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound tag = list.getCompoundTagAt(i);
            try {
                TowerCollapsePlan plan = new TowerCollapsePlan(tag.getInteger("Bottom"), tag.getInteger("Top"),
                        tag.getBoolean("Underground"));
                Collapse c = new Collapse(tag.getInteger("X"), tag.getInteger("Z"), plan,
                        tag.getInteger("Type"), tag.getBoolean("Spawners"), null);
                c.stage = tag.getInteger("Stage");
                if (c.stage < 0 || c.stage >= plan.stages()) continue;
                c.elapsed = Math.max(0, Math.min(plan.delay(c.stage) - 1, tag.getInteger("Elapsed")));
                active.add(c);
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed saved entries instead of exploding unknown terrain.
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (Collapse c : active) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("X", c.x);
            tag.setInteger("Z", c.z);
            tag.setInteger("Bottom", c.plan.bottom);
            tag.setInteger("Top", c.plan.top);
            tag.setBoolean("Underground", c.plan.underground);
            tag.setInteger("Type", c.type);
            tag.setBoolean("Spawners", c.clearSpawners);
            tag.setInteger("Stage", c.stage);
            tag.setInteger("Elapsed", c.elapsed);
            list.appendTag(tag);
        }
        nbt.setTag("Collapses", list);
    }

    public static final class Events {
        @SubscribeEvent
        public void tick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer)) return;
            TowerCollapseWorld data = data(event.world, false);
            if (data != null && !data.active.isEmpty()) data.tick((WorldServer) event.world);
        }
    }

    private static final class Collapse {
        final int x, z, type;
        final TowerCollapsePlan plan;
        final boolean clearSpawners;
        final Entity killer;
        int stage, elapsed;

        Collapse(int x, int z, TowerCollapsePlan plan, int type, boolean clearSpawners, Entity killer) {
            this.x = x;
            this.z = z;
            this.plan = plan;
            this.type = type;
            this.clearSpawners = clearSpawners;
            this.killer = killer;
        }
    }
}
