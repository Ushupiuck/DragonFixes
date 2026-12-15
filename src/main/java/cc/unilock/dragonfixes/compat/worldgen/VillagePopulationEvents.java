package cc.unilock.dragonfixes.compat.worldgen;

import java.util.Map;
import java.util.WeakHashMap;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

public final class VillagePopulationEvents {
    private static final VillagePopulationEvents INSTANCE = new VillagePopulationEvents();
    private final Map<World, VillagePopulation> worlds = new WeakHashMap<>();

    private VillagePopulationEvents() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(INSTANCE);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void afterPopulation(PopulateChunkEvent.Post event) {
        if (event.world.isRemote) return;
        synchronized (worlds) {
            VillagePopulation population = worlds.get(event.world);
            if (event.hasVillageGenerated && population == null) {
                population = new VillagePopulation();
                worlds.put(event.world, population);
            }
            if (population != null) {
                population.record(event.chunkX, event.chunkZ, event.hasVillageGenerated);
            }
        }
    }

    @SubscribeEvent
    public void unload(WorldEvent.Unload event) {
        synchronized (worlds) {
            worlds.remove(event.world);
        }
    }

    public static boolean overlaps(World world, int minX, int minZ, int maxX, int maxZ) {
        synchronized (INSTANCE.worlds) {
            VillagePopulation population = INSTANCE.worlds.get(world);
            return population != null && population.overlaps(minX, minZ, maxX, maxZ);
        }
    }
}
