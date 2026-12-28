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
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "ovh.corail.tombstone.helper.DeathHandler", remap = false)
abstract class TombstoneExperienceMixin {
    // Corail records XP before Smart Keep evaluates drops, then restores it after the player clone.
    // Use its preservation path for XP alone so the killer cannot also receive protected XP.
    @ModifyArg(method = "onPlayerDead", index = 2, remap = false,
        at = @At(value = "INVOKE", remap = false,
            target = "Lovh/corail/tombstone/helper/DeathHandler;storeExperience(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/damagesource/DamageSource;ZLnet/minecraft/nbt/CompoundTag;)V"))
    private boolean tyr$preserveExperience(ServerPlayer player, DamageSource source, boolean preserved, CompoundTag data) {
        if (preserved || !CompatibilityConfig.smartKeepXp()) return preserved;
        var killer = source.getEntity();
        return ConditionsManager.getInstance().matches(player, source,
                killer != null ? killer : player.getKillCredit(), SmartKeepInventory.EXPERIENCE);
    }
}
