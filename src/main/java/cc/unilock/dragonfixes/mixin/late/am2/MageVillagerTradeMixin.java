package cc.unilock.dragonfixes.mixin.late.am2;

import java.util.ArrayList;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.kuba6000.mobsinfo.api.IVillagerInfoProvider;
import com.kuba6000.mobsinfo.api.VillagerTrade;

import am2.blocks.BlocksCommonProxy;
import am2.entities.ai.MageVillagerTrade;
import am2.items.ItemOre;
import am2.items.ItemsCommonProxy;

/** Supply MobsInfo's display data without running or replacing AM2's randomized trade handler. */
@Mixin(value = MageVillagerTrade.class, remap = false)
public abstract class MageVillagerTradeMixin implements IVillagerInfoProvider {

    @Override
    public void provideTrades(EntityVillager villager, int profession, ArrayList<VillagerTrade> trades) {
        // AM2 Legacy 2.1.0 uses five pools. Use their declared weights instead of
        // depending on the iteration order of a temporary HashMap of ItemStacks.
        double essence = 0.15 / (1000 + 12 * 120 + 250);
        dragonfixes$offer(
            trades,
            new ItemStack(ItemsCommonProxy.itemOre, 1, ItemOre.META_ARCANEASH),
            5,
            1000 * essence);
        for (int meta = 0; meta < 13; meta++) {
            boolean pure = meta == 11;
            dragonfixes$offer(
                trades,
                new ItemStack(ItemsCommonProxy.essence, 1, meta),
                pure ? 16 : 7,
                (pure ? 250 : 120) * essence);
        }
        dragonfixes$offer(trades, new ItemStack(ItemsCommonProxy.spellBook), 4, 0.15);

        double focus = 0.40 / (500 + 7 * 250 + 50);
        dragonfixes$offer(trades, new ItemStack(ItemsCommonProxy.lesserFocus), 5, 500 * focus);
        dragonfixes$offer(trades, new ItemStack(ItemsCommonProxy.greaterFocus), 11, 50 * focus);
        for (Item item : new Item[] { ItemsCommonProxy.standardFocus, ItemsCommonProxy.chargeFocus,
            ItemsCommonProxy.manaFocus, ItemsCommonProxy.playerFocus, ItemsCommonProxy.itemFocus,
            ItemsCommonProxy.creatureFocus, ItemsCommonProxy.mobFocus }) {
            dragonfixes$offer(trades, new ItemStack(item), 7, 250 * focus);
        }
        for (Item item : new Item[] { ItemsCommonProxy.mageHood, ItemsCommonProxy.mageArmor,
            ItemsCommonProxy.mageLeggings, ItemsCommonProxy.mageBoots }) {
            dragonfixes$offer(trades, new ItemStack(item), 9, 0.10 * 750 / 4000);
        }
        for (Item item : new Item[] { ItemsCommonProxy.battlemageHood, ItemsCommonProxy.battlemageArmor,
            ItemsCommonProxy.battlemageLeggings, ItemsCommonProxy.battlemageBoots }) {
            dragonfixes$offer(trades, new ItemStack(item), 17, 0.10 * 250 / 4000);
        }
        dragonfixes$offer(trades, new ItemStack(BlocksCommonProxy.seerStone), 1, 0.20);
    }

    @Unique
    private static void dragonfixes$offer(ArrayList<VillagerTrade> trades, ItemStack output, int max, double weight) {
        // AM2 actually charges nextInt(abs(max - min) + min) + 1, hence 1..max.
        // MobsInfo adds path weights for every occurrence, including duplicates.
        // The number of independent draws is uniform from one to four.
        VillagerTrade.TradeItem price = VillagerTrade.createItem(Items.emerald);
        if (max > 1) price.withPossibleSizes(1, max);
        trades.add(
            VillagerTrade.create(price, VillagerTrade.createItem(output))
                .withChance(2.5 * weight));
    }
}
