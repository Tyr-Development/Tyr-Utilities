package io.github.heatwaveqc.tyr.utilities.candles;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;

/** The recipe's example is only for display. Match any active Hexerei effect on an actual layer. */
record EnchantedCandle(CustomData example) implements ICustomIngredient {
    static final IngredientType<EnchantedCandle> TYPE = new IngredientType<>(
            CustomData.CODEC.fieldOf("example").xmap(EnchantedCandle::new, EnchantedCandle::example));
    private static final ResourceLocation CANDLE = ResourceLocation.parse("hexerei:candle");
    private static final List<String> LAYERS = List.of("glow", "herb", "swirl", "base");
    private static final String MELTING = "meltingSpeedMultiplier";

    @Override public IngredientType<?> getType() { return TYPE; }
    @Override public boolean isSimple() { return false; }

    @Override public Stream<ItemStack> getItems() {
        return BuiltInRegistries.ITEM.getOptional(CANDLE).stream().map(item -> {
            ItemStack stack = new ItemStack(item);
            stack.set(DataComponents.CUSTOM_DATA, example);
            return stack;
        });
    }

    static boolean isCandle(ItemStack stack) {
        return !stack.isEmpty() && CANDLE.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }

    @Override public boolean test(ItemStack stack) {
        return isCandle(stack) && layer(data(stack)) != null;
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    // CandleEffects accepts registered mob effects and two special effects in Hexerei 0.5.0.3.
    static CompoundTag layer(CompoundTag data) {
        String id = data.getString("effect");
        ResourceLocation effect = ResourceLocation.tryParse(id);
        if (effect == null || !id.equals(effect.toString())) return null;
        if (!id.equals("hexerei:growth_effect") && !id.equals("hexerei:sunshine_effect")
                && !BuiltInRegistries.MOB_EFFECT.containsKey(effect)) return null;
        CompoundTag selected = null;
        for (String key : LAYERS) {
            if (!data.contains(key)) continue;
            CompoundTag layer = data.getCompound(key);
            String texture = layer.getString("layer");
            if (texture.isEmpty() || ResourceLocation.tryParse(texture) == null) return null;
            // The product must still be positive. Exclude already eternal or corrupt candles.
            float speed = layer.contains(MELTING) ? layer.getFloat(MELTING) : 1.0f;
            if (!Float.isFinite(speed) || speed <= 0.0f) return null;
            if (selected == null) selected = layer;
        }
        return selected;
    }

    static ItemStack upgrade(ItemStack consumed) {
        ItemStack result = consumed.copyWithCount(1);
        CompoundTag tag = data(consumed);
        CompoundTag layer = layer(tag);
        if (layer != null) {
            layer.putFloat(MELTING, 0.0f);
            result.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
        return result;
    }
}
