package io.github.heatwaveqc.tyr.utilities.candles;

import com.klikli_dev.occultism.common.blockentity.GoldenSacrificialBowlBlockEntity;
import com.klikli_dev.occultism.common.ritual.CraftRitual;
import com.klikli_dev.occultism.common.ritual.RitualFactory;
import com.klikli_dev.occultism.crafting.recipe.RitualRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Occultism handles validation, payment, particles, and delivery to a bowl or the world. */
final class CandleRitual extends CraftRitual {
    static void register(IEventBus bus) {
        var ingredients = DeferredRegister.create(NeoForgeRegistries.Keys.INGREDIENT_TYPES, "tmm_safe_spawn");
        ingredients.register("enchanted_candle", () -> EnchantedCandle.TYPE);
        ingredients.register(bus);

        var rituals = DeferredRegister.<RitualFactory>create(
                ResourceLocation.parse("occultism:ritual_factories"), "tmm_safe_spawn");
        rituals.register("eternal_candle", () -> new RitualFactory(CandleRitual::new));
        rituals.register(bus);
    }

    private CandleRitual(RitualRecipe recipe) {
        super(recipe);
    }

    @Override
    public void dropResult(Level level, BlockPos pos, GoldenSacrificialBowlBlockEntity bowl,
            Player player, ItemStack preview, boolean dropInWorld) {
        // Use the exact item taken by the bowl, never another candle in range or the recipe preview.
        for (ItemStack consumed : bowl.consumedIngredients) {
            if (EnchantedCandle.isCandle(consumed)) {
                super.dropResult(level, pos, bowl, player, EnchantedCandle.upgrade(consumed), dropInWorld);
                return;
            }
        }
    }
}
