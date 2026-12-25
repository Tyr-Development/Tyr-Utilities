package io.github.heatwaveqc.tyr.utilities;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.EncoderException;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.network.connection.ConnectionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import vazkii.akashictome.MorphingHandler;
import vazkii.akashictome.Registries;
import vazkii.akashictome.data_components.ToolContentComponent;

import static org.junit.jupiter.api.Assertions.*;

class AkashicBookIsolationTest {
    @Test void droppedBookMustNotEmptyAnEarlierEquipmentSnapshot(@TempDir Path directory) {
        var spec = CompatibilityConfig.SPEC;
        boolean load = !spec.isLoaded();
        if (load) ConfigTracker.INSTANCE.loadConfigs(ModConfig.Type.COMMON, directory);
        ModConfigSpec.BooleanValue option = spec.getValues().get("akashicBookIsolation");
        boolean previous = option.get();
        try {
            assertFalse(option.getDefault());
            option.set(false);
            checkMorph(false);
            option.set(true);
            checkMorph(true);
        } finally {
            option.set(previous);
            if (load) ConfigTracker.INSTANCE.unloadConfigs(ModConfig.Type.COMMON);
        }
    }

    private static void checkMorph(boolean enabled) {
        assertEquals(enabled, CompatibilityConfig.akashicBookIsolation());

        // Stand in for a mod guide with a real book carrying a distinct component.
        var book = new ItemStack(Items.BOOK);
        book.set(Registries.DEFINED_MOD, "ars_nouveau");
        book.set(DataComponents.CUSTOM_NAME, Component.literal("Notebook"));
        var original = book.copy();
        var other = new ItemStack(Items.MAP);
        var tome = new ItemStack(Registries.TOME.get());
        tome.set(Registries.TOOL_CONTENT, new ToolContentComponent(List.of(book, other)));
        var snapshot = tome.copy();
        var selected = MorphingHandler.makeMorphedStack(tome, "ars_nouveau", false);
        assertTrue(selected.is(Items.BOOK));
        assertEquals(List.of(other), selected.get(Registries.TOOL_CONTENT).getItems());
        assertEquals("ars_nouveau", selected.get(Registries.DEFINED_MOD));
        var dropped = selected.split(1);
        assertEquals(1, dropped.getCount());
        assertTrue(selected.isEmpty());
        if (enabled) {
            var restored = MorphingHandler.makeMorphedStack(dropped, "minecraft", true);
            assertTrue(restored.is(Registries.TOME.get()));
            assertEquals(List.of(other), restored.get(Registries.TOOL_CONTENT).getItems());
            assertTrue(ItemStack.matches(original, book));
            assertDoesNotThrow(() -> encode(restored));
            assertDoesNotThrow(() -> encode(snapshot));
        } else {
            assertTrue(book.isEmpty());
            var error = assertThrows(EncoderException.class, () -> encode(snapshot));
            assertTrue(error.getMessage().contains("Empty ItemStack not allowed"));
        }
    }

    private static void encode(ItemStack stack) {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
                RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY), ConnectionType.NEOFORGE);
        try {
            ItemStack.STREAM_CODEC.encode(buffer, stack);
        } finally {
            buffer.release();
        }
    }
}
