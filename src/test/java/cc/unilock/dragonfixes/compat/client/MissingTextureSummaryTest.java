package cc.unilock.dragonfixes.compat.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.util.ResourceLocation;

import org.junit.Test;

public class MissingTextureSummaryTest {

    @Test
    public void reportLargestDomainsFirstWithoutChangingForgeData() {
        Map<String, Collection<ResourceLocation>> missing = new HashMap<>();
        missing.put("z", Arrays.asList(new ResourceLocation("z:b"), new ResourceLocation("z:a")));
        missing.put("b", Collections.singleton(new ResourceLocation("b:blocks/one.png")));
        missing.put("a", Collections.singleton(new ResourceLocation("a:item")));
        assertEquals("z=2 (a), a=1 (item), b=1 (blocks/one.png)", MissingTextureSummary.describe(missing));
        assertEquals(
            "b",
            missing.get("z")
                .iterator()
                .next()
                .getResourcePath());
    }

    @Test
    public void preserveOverflowCountWithoutDumpingEveryPath() {
        Map<String, Collection<ResourceLocation>> missing = new HashMap<>();
        assertEquals("", MissingTextureSummary.describe(missing));
        for (int i = 0; i < 20; ++i) {
            missing.put("test" + i, Collections.singleton(new ResourceLocation("test" + i, "block")));
        }
        String summary = MissingTextureSummary.describe(missing);
        assertTrue(summary.endsWith("others=8"));
        assertEquals(13, summary.split(", ").length);
    }
}
