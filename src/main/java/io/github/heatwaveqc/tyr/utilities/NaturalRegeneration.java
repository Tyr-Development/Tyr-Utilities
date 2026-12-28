package io.github.heatwaveqc.tyr.utilities;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;

/** Bounded natural planting when NeoForge has decided to discard an expired drop. */
@Mod("tmm_safe_spawn")
public final class NaturalRegeneration {
    private static final TagKey<Item> EXCLUDED = tag("excluded");
    private static final ModConfigSpec SPEC;
    static final ModConfigSpec.BooleanValue ENABLED;
    static final ModConfigSpec.IntValue DISPERSAL_RADIUS;
    private static final List<Group> GROUPS;
    private static boolean checkClaims;

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.comment("Let dropped plants take root at natural expiry.")
                .define("enabled", false);
        DISPERSAL_RADIUS = builder.comment("Leave at zero to plant only at the drop. For stacks, 1 or 2 also tries eight surrounding sites at that distance, one unit per site.")
                .defineInRange("dispersalRadius", 0, 0, 2);
        GROUPS = List.of("saplings", "crops", "flowers", "fungi", "stalks", "aquatic", "cover").stream()
                .map(name -> new Group(tag(name), builder.defineInRange(name + "Chance", 1.0, 0.0, 1.0)))
                .toList();
        SPEC = builder.build();
    }

    public NaturalRegeneration(ModContainer container) {
        var mods = ModList.get();
        var chunks = mods.getModContainerById("ftbchunks");
        checkClaims = chunks.isPresent();
        if (checkClaims && !supported(chunks.get().getModInfo().getVersion().toString(),
                mods.getModContainerById("ftblibrary").map(m -> m.getModInfo().getVersion().toString()).orElse(""))) return;
        container.registerConfig(ModConfig.Type.SERVER, SPEC, "tyr-utilities-regeneration-server.toml");
    }

    static boolean supported(String chunks, String library) {
        return "2101.1.24".equals(chunks) && "2101.1.40".equals(library);
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("tyr_utilities", "regeneration/" + name));
    }

    private record Group(TagKey<Item> items, ModConfigSpec.DoubleValue chance) {}

    // Tags select policy. Only ordinary single-block planting mechanics may opt in.
    static Block plant(ItemStack stack) {
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return null;
        var item = stack.getItem();
        if (item.getClass() != BlockItem.class && item.getClass() != ItemNameBlockItem.class) return null;
        var block = ((BlockItem) item).getBlock();
        if (block instanceof BushBlock && !(block instanceof DoublePlantBlock)
                || block == Blocks.SUGAR_CANE || block == Blocks.BAMBOO || block == Blocks.CACTUS
                || block == Blocks.CHORUS_FLOWER || block == Blocks.CAVE_VINES
                || block == Blocks.KELP || block == Blocks.SEAGRASS || block == Blocks.MOSS_CARPET) return block;
        return null;
    }

    static boolean vacant(Block plant, BlockState target) {
        if (plant == Blocks.KELP || plant == Blocks.SEAGRASS) {
            return target.is(Blocks.WATER) && target.getFluidState().isSource();
        }
        return target.isAir();
    }

    public static void onExpiry(ItemEntity drop) {
        if (!SPEC.isLoaded() || !ENABLED.get() || drop.isRemoved() || !(drop.level() instanceof ServerLevel level)) return;
        var stack = drop.getItem();
        var block = plant(stack);
        if (block == null || stack.is(EXCLUDED)) return;
        for (var group : GROUPS) {
            if (!stack.is(group.items)) continue;
            double chance = group.chance.get();
            if (chance <= 0) return;
            // On farmland or soul sand the drop and its support share a block position.
            var center = drop.blockPosition();
            if (drop.isSupportedBy(center)) center = center.above();
            for (var pos : sites(center, DISPERSAL_RADIUS.get(), stack.getCount())) {
                if (drop.isRemoved() || drop.getItem() != stack || stack.isEmpty()) break;
                if (chance >= 1 || level.random.nextDouble() < chance) place(drop, level, pos, stack, block);
            }
            return;
        }
    }

    // Freeze the attempt budget before any placement consumes an item. A veto still uses one attempt.
    static List<BlockPos> sites(BlockPos center, int radius, int count) {
        if (count <= 0) return List.of();
        if (radius == 0 || count == 1) return List.of(center);
        var result = new ArrayList<BlockPos>(Math.min(count, 9));
        for (var offset : BlockPos.spiralAround(BlockPos.ZERO, 1, Direction.EAST, Direction.SOUTH)) {
            result.add(center.offset(offset.multiply(radius)));
            if (result.size() == count) break;
        }
        return result;
    }

    private static void place(ItemEntity drop, ServerLevel level, BlockPos pos, ItemStack stack, Block block) {
        if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.isAreaLoaded(pos, 2) || protectedSpawn(level, pos)
                || checkClaims && !Claims.unclaimed(level, pos)) return;
        var target = level.getBlockState(pos);
        if (!vacant(block, target)) return;
        var face = block == Blocks.CAVE_VINES ? Direction.DOWN : Direction.UP;
        var context = new DirectionalPlaceContext(level, pos, face.getOpposite(), stack, face);
        if (!context.getClickedPos().equals(pos) || !context.canPlace()) return;
        var state = block.getStateForPlacement(context);
        if (state == null || state.hasBlockEntity() || !state.canSurvive(level, pos)
                || !level.isUnobstructed(state, pos, CollisionContext.empty())) return;

        // Same pre-placement veto as NeoForge's non-player Enderman placement.
        if (EventHooks.onBlockPlace(drop, BlockSnapshot.create(level.dimension(), level, pos), face)
                || level.getBlockState(pos) != target || drop.isRemoved() || drop.getItem() != stack || stack.isEmpty()) return;
        if (level.setBlockAndUpdate(pos, state) && level.getBlockState(pos).is(state.getBlock())) stack.shrink(1);
    }

    private static boolean protectedSpawn(ServerLevel level, BlockPos pos) {
        var server = level.getServer();
        int radius = server.getSpawnProtectionRadius();
        if (radius <= 0 || level.dimension() != Level.OVERWORLD || server.getPlayerList().getOps().isEmpty()) return false;
        var spawn = level.getLevelData().getSpawnPos();
        return Math.max(Math.abs(pos.getX() - spawn.getX()), Math.abs(pos.getZ() - spawn.getZ())) <= radius;
    }

    // A natural placement has no player, team, or bypass privileges.
    private static final class Claims {
        static boolean unclaimed(ServerLevel level, BlockPos pos) {
            var api = dev.ftb.mods.ftbchunks.api.FTBChunksAPI.api();
            return api.isManagerLoaded() && api.getManager().getChunk(new dev.ftb.mods.ftblibrary.math.ChunkDimPos(level, pos)) == null;
        }
    }
}
