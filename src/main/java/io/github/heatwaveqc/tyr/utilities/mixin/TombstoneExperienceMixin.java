package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.flemmli97.smartkeepinventory.SmartKeepInventory;
import io.github.flemmli97.smartkeepinventory.data.ConditionsManager;
import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "ovh.corail.tombstone.helper.DeathHandler", remap = false)
abstract class TombstoneExperienceMixin {
    // Corail snapshots XP before Smart Keep evaluates drops and restores it after the clone.
    // Let Smart Keep retain the original level and bar without a second conversion or PvP payout.
    @Inject(method = "storeExperience(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/damagesource/DamageSource;ZLnet/minecraft/nbt/CompoundTag;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void tyr$keepExperience(ServerPlayer player, DamageSource source, boolean preserved,
                                    CompoundTag data, CallbackInfo callback) {
        if (!CompatibilityConfig.smartKeepXp()) return;
        var killer = source.getEntity();
        if (ConditionsManager.getInstance().matches(player, source,
                killer != null ? killer : player.getKillCredit(), SmartKeepInventory.EXPERIENCE)) {
            callback.cancel();
        }
    }
}
