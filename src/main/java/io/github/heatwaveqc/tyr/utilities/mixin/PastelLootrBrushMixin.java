package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.PastelBrushing;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Lootr keeps the table and tracks completion per player. A shared "claimed" flag would deny later players.
@Pseudo
@Mixin(targets = "noobanidus.mods.lootr.common.block.entity.LootrBrushableBlockEntity", remap = false)
abstract class PastelLootrBrushMixin {
    @Shadow public abstract ResourceKey<LootTable> getInfoLootTable();

    @Inject(method = "IBrushable$brush", at = @At("RETURN"), remap = false)
    private void tyr$finishLootrBrush(long time, Player player, Direction face, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && player instanceof ServerPlayer server && PastelBrushing.eligible(getInfoLootTable())) {
            PastelBrushing.reward(server, ((BlockEntity)(Object)this).getBlockPos(), face);
        }
    }
}
