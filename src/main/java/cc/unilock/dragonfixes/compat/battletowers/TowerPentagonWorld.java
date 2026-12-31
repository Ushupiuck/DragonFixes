package cc.unilock.dragonfixes.compat.battletowers;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.ChunkProviderServer;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;

public final class TowerPentagonWorld extends WorldSavedData {
    private static final String NAME = "DragonFixesBattleTowerRetries";
    private static final Map<World, TowerPentagons> PATTERNS = new WeakHashMap<>();
    private final TowerRetryQueue retries = new TowerRetryQueue();

    public TowerPentagonWorld(String name) {
        super(name);
    }

    private static TowerPentagons pattern(World world) {
        synchronized (PATTERNS) {
            return PATTERNS.computeIfAbsent(world,
                    w -> new TowerPentagons(w.getSeed(), w.provider.dimensionId));
        }
    }

    private static TowerPentagonWorld data(World world) {
        if (world.perWorldStorage == null) return null;
        TowerPentagonWorld data = (TowerPentagonWorld) world.perWorldStorage.loadData(TowerPentagonWorld.class, NAME);
        if (data == null) {
            data = new TowerPentagonWorld(NAME);
            world.perWorldStorage.setData(NAME, data);
        }
        return data;
    }

    public static boolean allows(World world, int chunkX, int chunkZ) {
        if (world.isRemote) return false;
        TowerPentagonWorld data = data(world);
        boolean retry = data != null && data.retries.consume(chunkX, chunkZ);
        if (retry) data.markDirty();
        return retry || pattern(world).isPrimary(chunkX, chunkZ);
    }

    public static boolean skipPlacement(World world, int x, int z) {
        return DragonFixesConfig.enablePentagonalBattleTowers && !world.isRemote
                && pattern(world).skipPlacement(x >> 4, z >> 4, DragonFixesConfig.battleTowerSkipChance);
    }

    public static void collision(World world, int x, int z) {
        if (!DragonFixesConfig.enablePentagonalBattleTowers || world.isRemote) return;
        int cx = x >> 4;
        int cz = z >> 4;
        TowerPentagons pattern = pattern(world);
        if (!pattern.isPrimary(cx, cz)) return;
        int[] retry = pattern.retry(cx, cz);
        // Never generate a new chunk in order to perform a retry. If the
        // destination is already populated, abandon it instead of retroactively
        // placing a structure in an explored area.
        if (Math.abs(16L * retry[0] + 8) >= 29999984 || Math.abs(16L * retry[1] + 8) >= 29999984
                || !pattern.retryClear(cx, cz, retry[0], retry[1])) return;
        if (alreadyPopulated(world.getChunkProvider(), retry[0], retry[1])) return;
        TowerPentagonWorld data = data(world);
        if (data != null && data.retries.offer(retry[0], retry[1])) {
            data.markDirty();
            DragonFixes.LOGGER.debug("Battle Towers: deferred collision retry from chunk {}, {} to {}, {}",
                    cx, cz, retry[0], retry[1]);
        }
    }

    static boolean alreadyPopulated(IChunkProvider provider, int x, int z) {
        // A retry needs the target's own population pass. Waiting for Hodgepodge's
        // completion of all four passes would queue retries for chunks that already had it.
        if (provider instanceof ChunkProviderServer) {
            // One read, with no path into loadChunk if the destination is absent.
            Chunk loaded = (Chunk) ((ChunkProviderServer) provider).loadedChunkHashMap
                    .getValueByKey(ChunkCoordIntPair.chunkXZ2Int(x, z));
            return loaded != null && loaded.isTerrainPopulated;
        }
        return provider.chunkExists(x, z) && provider.provideChunk(x, z).isTerrainPopulated;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        retries.clear();
        if (nbt.getInteger("LayoutVersion") != 2) return;
        NBTTagList list = nbt.getTagList("Pending", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            retries.offer(entry.getInteger("X"), entry.getInteger("Z"));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (long key : retries.snapshot()) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setInteger("X", (int) (key >> 32));
            entry.setInteger("Z", (int) key);
            list.appendTag(entry);
        }
        nbt.setInteger("LayoutVersion", 2);
        nbt.setTag("Pending", list);
    }
}
