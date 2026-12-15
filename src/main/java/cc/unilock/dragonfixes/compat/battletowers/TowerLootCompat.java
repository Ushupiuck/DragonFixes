package cc.unilock.dragonfixes.compat.battletowers;

import java.io.File;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameData;

import cc.unilock.dragonfixes.DragonFixes;
import cc.unilock.dragonfixes.DragonFixesConfig;

/** Imports the installed pack's normal Roguelike loot rules, not its dungeon layout or chest counts. */
public final class TowerLootCompat {
    private static volatile List<List<Pool>> tiers = new ArrayList<>();

    private TowerLootCompat() {}

    public static void initialize() {
        if (!DragonFixesConfig.fixBattleTowerLoot || !Loader.isModLoaded("AS_BattleTowers")
                || !Loader.isModLoaded("Roguelike")) return;
        File directory = new File(Loader.instance().getConfigDir(), "roguelike_dungeons/settings");
        List<List<Pool>> loaded = new ArrayList<>();
        for (int i = 0; i < 5; i++) loaded.add(new ArrayList<>());
        Set<String> visited = new HashSet<>();
        Set<String> rejected = new HashSet<>();
        // GTNH's builtin:loot override inherits this root; do not import unrelated biome or reward files.
        loadFile(directory, "loot_all", visited, rejected, loaded);
        tiers = loaded;
        DragonFixes.LOGGER.info("Battle Towers loot: imported {} settings files; pools per tier {} / {} / {} / {} / {}; skipped {} invalid entries.",
                visited.size(), loaded.get(0).size(), loaded.get(1).size(), loaded.get(2).size(),
                loaded.get(3).size(), loaded.get(4).size(), rejected.size());
        if (!rejected.isEmpty()) DragonFixes.LOGGER.debug("Battle Towers loot: rejected entries {}", rejected);
    }

    private static void loadFile(File directory, String name, Set<String> visited, Set<String> rejected,
            List<List<Pool>> loaded) {
        if (!name.matches("[A-Za-z0-9_-]+") || !visited.add(name)) return;
        File file = new File(directory, name + ".json");
        if (!file.isFile()) return;
        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            // Gson's parser accepts the commented-out reward rules in GTNH's JSON.
            JsonObject settings = new JsonParser().parse(reader).getAsJsonObject();
            if (settings.has("inherit") && settings.get("inherit").isJsonArray()) {
                for (JsonElement parent : settings.getAsJsonArray("inherit")) {
                    loadFile(directory, parent.getAsString(), visited, rejected, loaded);
                }
            }
            if (!settings.has("loot_rules")) return;
            for (JsonElement element : settings.getAsJsonArray("loot_rules")) {
                try {
                    JsonObject rule = element.getAsJsonObject();
                    int weight = ruleWeight(rule);
                    if (weight <= 0 || !rule.has("loot") || !rule.has("level")) continue;
                    List<Pool> nodes = parseNodes(rule.getAsJsonArray("loot"), rejected);
                    if (nodes.isEmpty()) continue;
                    Pool pool = new Pool(weight, nodes, null, 1, 1, 0);
                    JsonElement levels = rule.get("level");
                    if (levels.isJsonArray()) {
                        for (JsonElement level : levels.getAsJsonArray()) addTier(loaded, level.getAsInt(), pool);
                    } else {
                        addTier(loaded, levels.getAsInt(), pool);
                    }
                } catch (RuntimeException e) {
                    rejected.add(name + ": malformed rule");
                }
            }
        } catch (Exception e) {
            DragonFixes.LOGGER.warn("Battle Towers loot: could not import " + file, e);
        }
    }

    private static void addTier(List<List<Pool>> loaded, int level, Pool pool) {
        if (level >= 0 && level < loaded.size()) loaded.get(level).add(pool);
    }

    // Preserve relative item weights inside each rule. Limit the influence of
    // dungeon-wide chest quantities so a small tower does not become a megadungeon.
    private static int ruleWeight(JsonObject rule) {
        if (rule.has("loot_pools") && rule.get("loot_pools").isJsonArray()) {
            int weight = 0;
            for (JsonElement entry : rule.getAsJsonArray("loot_pools")) {
                weight = Math.max(weight, poolWeight(entry.getAsJsonObject()));
            }
            return weight;
        }
        return poolWeight(rule);
    }

    private static int poolWeight(JsonObject rule) {
        String type = rule.has("type") ? rule.get("type").getAsString() : "";
        if ("REWARD".equalsIgnoreCase(type) || "STARTER".equalsIgnoreCase(type)
                || "EMPTY".equalsIgnoreCase(type)) return 0;
        return Math.max(0, Math.min(4, integer(rule, "quantity", 1)));
    }

    private static int integer(JsonObject object, String key, int fallback) {
        return object.has(key) ? object.get(key).getAsInt() : fallback;
    }

    private static List<Pool> parseNodes(JsonArray entries, Set<String> rejected) {
        List<Pool> nodes = new ArrayList<>();
        for (JsonElement element : entries) {
            String name = "malformed item";
            try {
                JsonObject entry = element.getAsJsonObject();
                int weight = integer(entry, "weight", 1);
                if (weight <= 0) continue;
                JsonElement data = entry.get("data");
                if (data.isJsonArray()) {
                    List<Pool> children = parseNodes(data.getAsJsonArray(), rejected);
                    if (!children.isEmpty()) nodes.add(new Pool(weight, children, null, 1, 1, 0));
                    continue;
                }
                JsonObject itemData = data.getAsJsonObject();
                name = itemData.get("name").getAsString();
                if (!GameData.getItemRegistry().containsKey(name)) {
                    rejected.add(name);
                    continue;
                }
                Item item = GameData.getItemRegistry().getObject(name);
                if (item == null) {
                    rejected.add(name);
                    continue;
                }
                int meta = integer(itemData, "meta", 0);
                int min = integer(itemData, "min", 1);
                int max = integer(itemData, "max", min);
                if (meta < 0 || min < 1 || max < min) {
                    rejected.add(name + ": invalid range or metadata");
                    continue;
                }
                ItemStack stack = new ItemStack(item, 1, meta);
                if (itemData.has("nbt")) {
                    NBTTagCompound nbt = parseNbt(itemData.get("nbt"));
                    if (nbt == null) {
                        rejected.add(name + ": invalid NBT");
                        continue;
                    }
                    stack.setTagCompound(nbt);
                }
                int limit = Math.min(64, stack.getMaxStackSize());
                if (limit < 1) continue;
                nodes.add(new Pool(weight, null, stack, Math.min(min, limit), Math.min(max, limit),
                        integer(itemData, "ench", 0)));
            } catch (Exception | LinkageError e) {
                rejected.add(name);
            }
        }
        return nodes;
    }

    private static NBTTagCompound parseNbt(JsonElement value) throws Exception {
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isString()) {
            NBTBase tag = JsonToNBT.func_150315_a(value.getAsString());
            return tag instanceof NBTTagCompound ? (NBTTagCompound) tag : null;
        }
        // Delegate Roguelike's typed JSON object format to its own parser; no hard mod dependency.
        Class<?> parser = Class.forName("greymerk.roguelike.util.JsonNBT");
        Method method = parser.getMethod("jsonToCompound", JsonElement.class);
        return (NBTTagCompound) method.invoke(null, value);
    }

    public static void populate(TileEntityChest chest, int stage, Random random) {
        List<List<Pool>> snapshot = tiers;
        int tier = TowerLootPolicy.tier(stage);
        if (tier >= snapshot.size()) return;
        List<Pool> pools = snapshot.get(tier);
        for (int roll = 0; roll < TowerLootPolicy.rollsPerHalf(stage); roll++) {
            Pool selected = TowerLootPolicy.choose(pools, pool -> pool.weight, random);
            if (selected == null) return;
            try {
                ItemStack stack = selected.roll(random);
                if (stack != null) putInEmptySlot(chest, random.nextInt(chest.getSizeInventory()), stack);
            } catch (RuntimeException | LinkageError e) {
                DragonFixes.LOGGER.debug("Battle Towers loot: skipped an item that failed to generate", e);
            }
        }
    }

    public static void putInEmptySlot(TileEntityChest chest, int start, ItemStack stack) {
        int size = chest.getSizeInventory();
        for (int i = 0; i < size; i++) {
            int slot = (start + i) % size;
            if (chest.getStackInSlot(slot) == null) {
                chest.setInventorySlotContents(slot, stack);
                return;
            }
        }
    }

    private static final class Pool {
        final int weight;
        final List<Pool> children;
        final ItemStack template;
        final int min, max, enchantment;

        Pool(int weight, List<Pool> children, ItemStack template, int min, int max, int enchantment) {
            this.weight = weight;
            this.children = children;
            this.template = template;
            this.min = min;
            this.max = max;
            this.enchantment = enchantment;
        }

        ItemStack roll(Random random) {
            if (children != null) {
                Pool selected = TowerLootPolicy.choose(children, pool -> pool.weight, random);
                return selected == null ? null : selected.roll(random);
            }
            ItemStack result = template.copy();
            result.stackSize = min + random.nextInt(TowerLootPolicy.range(min, max));
            if (enchantment > 0 && enchantment <= 30) {
                EnchantmentHelper.addRandomEnchantment(random, result, enchantment);
            }
            return result;
        }
    }
}
