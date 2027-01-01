package cc.unilock.dragonfixes.compat.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import net.minecraft.util.ResourceLocation;

/** A bounded startup summary. Forge still owns the texture sets and their lifetime. */
public final class MissingTextureSummary {

    private static final int MAX_DOMAINS = 12;

    private MissingTextureSummary() {}

    public static String describe(Map<String, Collection<ResourceLocation>> missing) {
        List<String> domains = new ArrayList<>(missing.keySet());
        domains.sort((a, b) -> {
            int byCount = Integer.compare(
                missing.get(b)
                    .size(),
                missing.get(a)
                    .size());
            return byCount != 0 ? byCount : a.compareTo(b);
        });
        StringJoiner result = new StringJoiner(", ");
        int others = 0;
        for (int i = 0; i < domains.size(); i++) {
            String domain = domains.get(i);
            Collection<ResourceLocation> textures = missing.get(domain);
            if (i >= MAX_DOMAINS) {
                others += textures.size();
            } else if (!textures.isEmpty()) {
                ResourceLocation sample = Collections.min(
                    textures,
                    (a, b) -> a.getResourcePath()
                        .compareTo(b.getResourcePath()));
                result.add(domain + "=" + textures.size() + " (" + sample.getResourcePath() + ")");
            }
        }
        if (others > 0) result.add("others=" + others);
        return result.toString();
    }
}
