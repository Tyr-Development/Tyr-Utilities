package io.github.heatwaveqc.tyr.utilities;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock;

@Mod("tmm_safe_spawn")
public final class CropHarvest {
    private static final TagKey<Block> NATIVE_HARVEST = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("tyr_utilities", "native_harvest"));
    private static final ModConfigSpec SPEC;
    static final ModConfigSpec.BooleanValue ENABLED;
    private final boolean checkClaims;

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.comment("Right-click ripe single-block crops, cocoa or nether wart to harvest and replant. Crouch to bypass.")
                .define("enabled", false);
        SPEC = builder.build();
    }

    public CropHarvest(ModContainer container) {
        var mods = ModList.get();
        var claims = mods.getModContainerById("ftbchunks").map(mod -> mod.getModInfo().getVersion().toString());
        checkClaims = claims.isPresent();
        if (!supports(mods.isLoaded("harvest_with_ease"), claims.orElse(null))) return;
        container.registerConfig(ModConfig.Type.SERVER, SPEC, "tyr-utilities-harvest-server.toml");
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onClick);
    }

    static boolean supports(boolean harvestWithEase, String claimsVersion) {
        return !harvestWithEase && (claimsVersion == null || claimsVersion.equals("2101.1.24"));
    }

    private void onClick(RightClickBlock event) {
        if (!SPEC.isLoaded() || !ENABLED.get() || event.getUseBlock().isFalse() || event.getUseItem().isFalse()) return;
        var player = event.getEntity();
        if (player instanceof FakePlayer || player.isSpectator() || !player.mayBuild() || player.isCrouching()) return;
        var level = event.getLevel();
        var pos = event.getPos();
        var state = level.getBlockState(pos);
        var next = replant(state);
        if (next == null || event.getHand() != harvestHand(player.getMainHandItem(), player.getOffhandItem())
                || !player.hasCorrectToolForDrops(state)) return;

        if (level instanceof ServerLevel server) {
            if (!(player instanceof ServerPlayer user) || !server.mayInteract(user, pos)
                    || checkClaims && !Claims.canEdit(user, event.getHand(), pos)) return;
            var food = user.getFoodData();
            if (server.getDifficulty() != Difficulty.PEACEFUL && food.getFoodLevel() + food.getSaturationLevel()
                    < Math.floor(food.getExhaustionLevel() / 4)) return;
            var seed = state.getCloneItemStack(event.getHitVec(), server, pos, user);
            if (seed.isEmpty()) return;
            var drops = Block.getDrops(state, server, pos, null, user, event.getItemStack());
            if (server.getBlockState(pos) != state || !server.setBlockAndUpdate(pos, next)) return;
            reserveSeed(drops, seed);
            for (var drop : drops) Block.popResource(server, pos, drop);
            user.causeFoodExhaustion(0.005F);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }

    static InteractionHand harvestHand(ItemStack main, ItemStack off) {
        return !main.canPerformAction(ItemAbilities.HOE_TILL) && off.canPerformAction(ItemAbilities.HOE_TILL)
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    static BlockState replant(BlockState state) {
        if (state.is(Blocks.COCOA) && state.getValue(CocoaBlock.AGE) == 2) return state.setValue(CocoaBlock.AGE, 0);
        if (state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) == 3) return state.setValue(NetherWartBlock.AGE, 0);
        // Only reset simple age-only crops. Other properties may represent a second half or persistent state.
        if (state.getBlock() instanceof CropBlock crop && !state.is(NATIVE_HARVEST)
                && !state.hasBlockEntity() && state.getProperties().size() == 1 && crop.isMaxAge(state)) {
            return crop.getStateForAge(0);
        }
        return null;
    }

    static void reserveSeed(List<ItemStack> drops, ItemStack seed) {
        for (var drop : drops) {
            if (!drop.isEmpty() && drop.is(seed.getItem())) {
                drop.shrink(1);
                return;
            }
        }
    }

    // Interaction permission alone does not grant edit permission in an FTB claim.
    private static final class Claims {
        static boolean canEdit(ServerPlayer user, InteractionHand hand, BlockPos pos) {
            var api = dev.ftb.mods.ftbchunks.api.FTBChunksAPI.api();
            return api.isManagerLoaded() && !api.getManager().shouldPreventInteraction(user, hand, pos,
                    dev.ftb.mods.ftbchunks.api.Protection.EDIT_BLOCK, null);
        }
    }
}
