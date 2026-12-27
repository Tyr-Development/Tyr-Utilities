package io.github.heatwaveqc.tyr.utilities.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

@Mod(value = "tmm_safe_spawn", dist = Dist.CLIENT)
public final class ClientUtilities {
    private static ModConfigSpec.BooleanValue foliageAttacks;

    public static boolean foliageAttacks() {
        return foliageAttacks != null && foliageAttacks.get();
    }

    public ClientUtilities(ModContainer container, IEventBus bus) {
        var builder = new ModConfigSpec.Builder();
        LightOverlay.register(builder, bus);
        var durability = builder.comment("Show remaining and maximum durability on item hover.")
                .define("showDurability", false);
        var zoom = builder.comment("Hold the Zoom key to magnify the view. Bind it in Controls.")
                .define("enableZoom", false);
        var foliage = builder.comment("Attack a target behind passable foliage instead of breaking the plant.")
                .define("foliageAttacks", false);
        if (!ModList.get().isLoaded("swingthroughgrass")) foliageAttacks = foliage;
        var spec = builder.build();
        container.registerConfig(ModConfig.Type.CLIENT, spec, "tyr-utilities-client.toml");

        if (!ModList.get().isLoaded("durabilitytooltip")) {
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ItemTooltipEvent.class, event -> {
                if (spec.isLoaded() && durability.get()) DurabilityTooltip.addDurability(event);
            });
        }
        if (!ModList.get().isLoaded("justzoom")) {
            bus.addListener(RegisterKeyMappingsEvent.class, event -> registerZoom(event, zoom));
        }
    }

    private static void registerZoom(RegisterKeyMappingsEvent event, ModConfigSpec.BooleanValue enabled) {
        var key = new KeyMapping("key.tyr_utilities.zoom", KeyConflictContext.IN_GAME,
                InputConstants.UNKNOWN, "key.categories.gameplay");
        event.register(key);
        var zoom = new Zoom();

        // Minecraft interpolates the modified value, including the return to normal.
        NeoForge.EVENT_BUS.addListener(ComputeFovModifierEvent.class, fov -> {
            if (fov.getPlayer() == Minecraft.getInstance().player && active(key, enabled)) {
                fov.setNewFovModifier(zoom.modify(fov.getNewFovModifier()));
            }
        });
        NeoForge.EVENT_BUS.addListener(InputEvent.MouseScrollingEvent.class, scroll -> {
            if (!active(key, enabled)) return;
            double wheel = scroll.getScrollDeltaY();
            zoom.scroll(wheel != 0 ? wheel : -scroll.getScrollDeltaX());
            scroll.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(LevelEvent.Unload.class, unload -> {
            if (unload.getLevel().isClientSide()) key.setDown(false);
        });
    }

    private static boolean active(KeyMapping key, ModConfigSpec.BooleanValue enabled) {
        if (!key.isDown() || !enabled.get()) return false;
        var game = Minecraft.getInstance();
        return game.player != null && game.getCameraEntity() == game.player && !game.player.isScoping();
    }
}
