package io.github.heatwaveqc.tyr.utilities;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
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
import net.neoforged.neoforge.event.level.BlockEvent;

@Mod("tmm_safe_spawn")
public final class CropHarvest {
    private static final TagKey<Block> NATIVE_HARVEST = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath("tyr_utilities", "native_harvest"));
    private static final ModConfigSpec SPEC;
    static final ModConfigSpec.BooleanValue ENABLED;
    private final boolean checkClaims;

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.comment("Right-click ripe crops, cocoa or nether wart to harvest. Pitchers need a spare pod to replant. Crouch to bypass.")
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
        boolean pitcher = state.is(Blocks.PITCHER_CROP);
        if (pitcher && state.getValue(PitcherCropBlock.HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
            state = level.getBlockState(pos);
            if (!state.is(Blocks.PITCHER_CROP)) return;
        }
        var next = replant(state);
        if (next == null || event.getHand() != harvestHand(player.getMainHandItem(), player.getOffhandItem())
                || !player.hasCorrectToolForDrops(state)) return;

        if (level instanceof ServerLevel server) {
            if (!(player instanceof ServerPlayer user) || !canEdit(server, user, event.getHand(), pos)
                    || pitcher && !canEdit(server, user, event.getHand(), pos.above())) return;
            var food = user.getFoodData();
            if (server.getDifficulty() != Difficulty.PEACEFUL && food.getFoodLevel() + food.getSaturationLevel()
                    < Math.floor(food.getExhaustionLevel() / 4)) return;
            var seed = state.getCloneItemStack(event.getHitVec(), server, pos, user);
            if (seed.isEmpty()) return;
            var sound = state.getSoundType(server, pos, user);
            List<ItemStack> drops = server.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)
                    ? Block.getDrops(state, server, pos, null, user, event.getItemStack()) : List.of();
            if (server.getBlockState(pos) != state) return;
            if (pitcher) {
                if (!harvestPitcher(server, user, pos, state, next, seed)) return;
            } else if (!server.setBlockAndUpdate(pos, next)) return;
            drops = payout(drops, pitcher ? ItemStack.EMPTY : seed);
            server.playSound(null, pos, sound.getBreakSound(), SoundSource.BLOCKS, sound.getVolume(), sound.getPitch());
            if (!drops.isEmpty()) {
                NeoForge.EVENT_BUS.post(new HarvestDrops(server, pos, state, user, event.getHand(), drops));
                for (var drop : drops) Block.popResource(server, pos, drop);
            }
            user.causeFoodExhaustion(0.005F);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }

    private boolean canEdit(ServerLevel server, ServerPlayer user, InteractionHand hand, BlockPos pos) {
        return server.mayInteract(user, pos) && (!checkClaims || Claims.canEdit(user, hand, pos));
    }

    private static boolean harvestPitcher(ServerLevel server, ServerPlayer user, BlockPos pos,
                                          BlockState base, BlockState sprout, ItemStack seed) {
        var top = pos.above();
        var upper = base.setValue(PitcherCropBlock.HALF, DoubleBlockHalf.UPPER);
        if (server.getBlockState(top) != upper) return false;

        // A ripe pitcher yields a plant. Survival replanting costs one inventory pod.
        var inventory = user.getInventory();
        ItemStack pod = ItemStack.EMPTY;
        if (!user.isCreative()) {
            int slot = inventory.findSlotMatchingItem(seed);
            if (slot < 0) {
                return server.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
            pod = inventory.getItem(slot);
        }
        if (!server.setBlockAndUpdate(pos, sprout)) return false;
        if (server.getBlockState(top) == upper) server.removeBlock(top, false);
        if (!pod.isEmpty()) pod.shrink(1);
        return true;
    }

    static InteractionHand harvestHand(ItemStack main, ItemStack off) {
        return !main.canPerformAction(ItemAbilities.HOE_TILL) && off.canPerformAction(ItemAbilities.HOE_TILL)
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    static BlockState replant(BlockState state) {
        if (state.is(NATIVE_HARVEST)) return null;
        if (state.is(Blocks.PITCHER_CROP) && state.getValue(PitcherCropBlock.HALF) == DoubleBlockHalf.LOWER
                && state.getValue(PitcherCropBlock.AGE) == PitcherCropBlock.MAX_AGE) {
            return state.setValue(PitcherCropBlock.AGE, 0);
        }
        if (state.is(Blocks.COCOA) && state.getValue(CocoaBlock.AGE) == 2) return state.setValue(CocoaBlock.AGE, 0);
        if (state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE) == 3) return state.setValue(NetherWartBlock.AGE, 0);
        // Only reset simple age-only crops. Other properties may represent a second half or persistent state.
        if (state.getBlock() instanceof CropBlock crop
                && !state.hasBlockEntity() && state.getProperties().size() == 1 && crop.isMaxAge(state)) {
            return crop.getStateForAge(0);
        }
        return null;
    }

    static List<ItemStack> payout(List<ItemStack> drops, ItemStack seed) {
        var result = new ArrayList<ItemStack>(drops.size());
        boolean reserve = !seed.isEmpty();
        for (var drop : drops) {
            if (reserve && !drop.isEmpty() && drop.is(seed.getItem())) {
                drop.shrink(1);
                reserve = false;
            }
            if (!drop.isEmpty()) result.add(drop);
        }
        return result;
    }

    /**
     * Server-only notification after a successful right-click harvest, before delivery.
     * The inherited state is the mature crop at its base. The world has already changed.
     * Listeners can adjust the mutable post-seed drops here. Utilities owns delivery.
     */
    public static final class HarvestDrops extends BlockEvent {
        private final ServerPlayer player;
        private final InteractionHand hand;
        private final List<ItemStack> drops;

        private HarvestDrops(ServerLevel level, BlockPos pos, BlockState state,
                             ServerPlayer player, InteractionHand hand, List<ItemStack> drops) {
            super(level, pos, state);
            this.player = player;
            this.hand = hand;
            this.drops = drops;
        }

        public ServerPlayer getPlayer() { return player; }
        public InteractionHand getHand() { return hand; }
        public List<ItemStack> getDrops() { return drops; }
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
