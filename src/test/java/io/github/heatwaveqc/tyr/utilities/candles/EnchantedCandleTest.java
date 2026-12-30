package io.github.heatwaveqc.tyr.utilities.candles;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EnchantedCandleTest {
    private static final String SPEED = "meltingSpeedMultiplier";

    @Test void requireBothAuditedProviders() {
        assertTrue(CandleCompatibility.supports("1.227.0", "0.5", "hexerei-0.5.0.3.jar"));
        assertFalse(CandleCompatibility.supports("1.227.1", "0.5", "hexerei-0.5.0.3.jar"));
        assertFalse(CandleCompatibility.supports("1.227.0", "0.5", "hexerei-0.5.0.2.jar"));
        assertFalse(CandleCompatibility.supports("1.227.0", null, null));
    }

    @Test void oneFloatChangesOnOneCopyOfTheConsumedItem() {
        for (String slot : List.of("herb", "glow", "swirl", "base")) {
            String effect = switch (slot) {
                case "herb" -> "hexerei:growth_effect";
                case "swirl" -> "hexerei:sunshine_effect";
                default -> "minecraft:water_breathing";
            };
            CompoundTag data = candle(slot, effect);
            if (!slot.equals("base")) data.put("base", candle("base", effect).getCompound("base"));
            var original = new ItemStack(Items.CANDLE, 3);
            original.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            original.set(DataComponents.CUSTOM_NAME, Component.literal("Keep me"));
            // A vanilla candle is a component stand-in, never a valid ritual input.
            var ingredient = new EnchantedCandle(CustomData.of(data));
            assertFalse(ingredient.isSimple());
            assertFalse(ingredient.test(original));
            var output = EnchantedCandle.upgrade(original);
            assertEquals(1, output.getCount());
            assertEquals(original.get(DataComponents.CUSTOM_NAME), output.get(DataComponents.CUSTOM_NAME));
            assertEquals(3, original.getCount());
            assertEquals(data, original.get(DataComponents.CUSTOM_DATA).copyTag());
            CompoundTag expected = data.copy();
            expected.getCompound(slot).putFloat(SPEED, 0.0f);
            assertEquals(expected, output.get(DataComponents.CUSTOM_DATA).copyTag());
            assertNull(EnchantedCandle.layer(expected));
        }
    }

    @Test void skipPlainInvalidAndAlreadyEternalCandles() {
        assertNull(EnchantedCandle.layer(new CompoundTag()));
        assertNull(EnchantedCandle.layer(candle("base", "")));
        assertNull(EnchantedCandle.layer(candle("glow", "invalid:null")));
        var data = candle("swirl", "hexerei:sunshine_effect");
        data.getCompound("swirl").remove("layer");
        assertNull(EnchantedCandle.layer(data));
        data = candle("glow", "minecraft:strength");
        data.put("base", candle("base", "").getCompound("base"));
        for (float speed : new float[]{Float.NaN, Float.POSITIVE_INFINITY, -1.0f, 0.0f}) {
            data.getCompound("base").putFloat(SPEED, speed);
            assertNull(EnchantedCandle.layer(data));
        }
    }

    private static CompoundTag candle(String slot, String effect) {
        var data = new CompoundTag();
        data.putString("effect", effect);
        data.putInt("height", 6);
        data.putInt("dyeColor", 123);
        var particles = new CompoundTag();
        particles.putString("particle0", "minecraft:effect");
        data.put("effectParticle", particles);
        var layer = new CompoundTag();
        layer.putString("layer", "hexerei:textures/block/potion_layer.png");
        layer.putFloat(SPEED, 1.5f);
        layer.putFloat("effectAmplifierMultiplier", 1.25f);
        data.put(slot, layer);
        return data;
    }
}
