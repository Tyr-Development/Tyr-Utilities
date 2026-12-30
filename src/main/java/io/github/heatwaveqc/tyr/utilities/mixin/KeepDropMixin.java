package io.github.heatwaveqc.tyr.utilities.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.heatwaveqc.tyr.utilities.keep.DeathRetention;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Change only the two native checks on this dying player, leaving GameRules untouched. */
@Mixin(Player.class)
abstract class KeepDropMixin {
    @ModifyExpressionValue(method = "dropEquipment", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean tyr$items(boolean vanilla) {
        return vanilla || DeathRetention.of(this) != DeathRetention.NONE;
    }

    @ModifyExpressionValue(method = "getBaseExperienceReward", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean tyr$xp(boolean vanilla) {
        return vanilla || DeathRetention.of(this) == DeathRetention.ITEMS_AND_XP;
    }
}
