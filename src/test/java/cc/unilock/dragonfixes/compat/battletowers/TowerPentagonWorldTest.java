package cc.unilock.dragonfixes.compat.battletowers;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;

import org.junit.Test;

public class TowerPentagonWorldTest {

    @Test
    public void checkOnlyTheLoadedDestinationAndItsOwnPopulationPass() {
        ChunkProviderServer provider = new ChunkProviderServer(null, null, null) {

            @Override
            public Chunk provideChunk(int x, int z) {
                throw new AssertionError("A tower retry must never request chunk generation");
            }
        };
        Chunk target = new Chunk(null, -12, 34);
        long key = ChunkCoordIntPair.chunkXZ2Int(-12, 34);
        assertFalse(TowerPentagonWorld.alreadyPopulated(provider, -12, 34));
        provider.loadedChunkHashMap.add(key, target);
        assertFalse(TowerPentagonWorld.alreadyPopulated(provider, -12, 34));
        target.isTerrainPopulated = true;
        assertTrue(TowerPentagonWorld.alreadyPopulated(provider, -12, 34));
        assertFalse(TowerPentagonWorld.alreadyPopulated(provider, 34, -12));
        provider.loadedChunkHashMap.remove(key);
        assertFalse(TowerPentagonWorld.alreadyPopulated(provider, -12, 34));
    }
}
