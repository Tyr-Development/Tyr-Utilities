package io.github.heatwaveqc.tyr.utilities;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

public final class PastelBrushing {
    private static final String ELIGIBLE = "tyr_utilities:pastel_brushing";
    private static final ResourceLocation SPRIG = ResourceLocation.fromNamespaceAndPath("pastel", "weeping_gala_sprig");
    private static final ResourceLocation SPROUT = ResourceLocation.fromNamespaceAndPath("pastel", "nightdew_sprout");
    private static final Set<String> TARGETS = Set.of(
            "archaeology/ocean_ruin_cold", "archaeology/ocean_ruin_warm",
            "archaeology/desert_pyramid", "archaeology/desert_well",
            "archaeology/trail_ruins_common", "archaeology/trail_ruins_rare");

    private PastelBrushing() {}

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA || !CompatibilityConfig.pastelBrushing()) return;
        if (ModList.get().getModContainerById("pastel")
                .map(mod -> "1.1.5.5".equals(mod.getModInfo().getVersion().toString())).orElse(false)) {
            // Skip only the broken archaeology modifier. Sniffer digging uses the same codec.
            event.addPackFinders(ResourceLocation.fromNamespaceAndPath("tmm_safe_spawn", "resourcepacks/pastel_brushing"),
                    PackType.SERVER_DATA, Component.literal("Pastel archaeology"),
                    PackSource.BUILT_IN, true, Pack.Position.TOP);
        }
    }

    public static boolean eligible(ResourceKey<LootTable> table) {
        return table != null && table.location().getNamespace().equals("minecraft")
                && TARGETS.contains(table.location().getPath());
    }

    // Vanilla clears the table on the first stroke. Persist eligibility, never a pre-rolled reward.
    public static void remember(CompoundTag data, ResourceKey<LootTable> table) {
        if (eligible(table)) data.putBoolean(ELIGIBLE, true);
        else data.remove(ELIGIBLE);
    }

    public static boolean take(CompoundTag data) {
        boolean eligible = data.getBoolean(ELIGIBLE);
        data.remove(ELIGIBLE);
        return eligible;
    }

    public static void reward(ServerPlayer player, BlockPos pos, Direction face) {
        if (!CompatibilityConfig.pastelBrushing()) return;
        var level = player.serverLevel();
        var stack = roll(level.random, BuiltInRegistries.ITEM.get(SPRIG), BuiltInRegistries.ITEM.get(SPROUT));
        if (!stack.isEmpty()) Block.popResourceFromFace(level, pos, face, stack);
    }

    static ItemStack roll(RandomSource random, Item sprig, Item sprout) {
        if (random.nextInt(20) != 0) return ItemStack.EMPTY;
        return new ItemStack(random.nextInt(4) == 0 ? sprig : sprout, 1 + random.nextInt(2));
    }
}
