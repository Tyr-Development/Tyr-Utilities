package io.github.heatwaveqc.tyr.utilities;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

@Mod("tmm_safe_spawn")
public final class DropMerging {
    private static final String PROVIDER = "getittogetherdrops";
    private static final TagKey<Item> IGNORED = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(PROVIDER, "ignored"));
    private static final TagKey<Item> DO_NOT_COMBINE = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(PROVIDER, "do_not_combine"));

    static final ModConfigSpec SPEC;
    static final ModConfigSpec.BooleanValue ENABLED;
    static final ModConfigSpec.DoubleValue RADIUS;
    static final ModConfigSpec.BooleanValue CHECK_Y;

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.comment("Customize the native dropped item merge search.").define("enabled", false);
        RADIUS = builder.comment("Radius in blocks. Large values can be expensive in dense piles.")
                .defineInRange("radius", 2.0, 0.5, 500.0);
        CHECK_Y = builder.comment("Also expand the search vertically.").define("checkY", true);
        SPEC = builder.build();
    }

    public DropMerging(ModContainer container) {
        if (!ModList.get().isLoaded(PROVIDER)) {
            container.registerConfig(ModConfig.Type.SERVER, SPEC, "tyr-utilities-drops-server.toml");
        }
    }

    /** A null box suppresses the query. Ignored items keep vanilla behavior even if both tags apply. */
    public static @Nullable AABB searchBox(ItemStack stack, AABB vanilla) {
        if (!SPEC.isLoaded() || !ENABLED.get() || stack.is(IGNORED)) return vanilla;
        if (stack.is(DO_NOT_COMBINE)) return null;

        // Vanilla already expanded the entity bounds by half a block on X and Z.
        double radius = RADIUS.get();
        return vanilla.inflate(radius - 0.5, CHECK_Y.get() ? radius : 0.0, radius - 0.5);
    }
}
