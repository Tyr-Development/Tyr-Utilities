package io.github.heatwaveqc.tyr.utilities.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.heatwaveqc.tyr.utilities.keep.DeathRetention;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Curios 9.6.1 applies its explicit server and item overrides after this default. */
@Pseudo
@Mixin(targets = "top.theillusivec4.curios.common.event.CuriosEventHandler", remap = false)
abstract class KeepCuriosMixin {
    @ModifyExpressionValue(method = "lambda$playerDrops$14", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private static boolean tyr$curios(boolean vanilla, @Local(argsOnly = true) LivingEntity victim) {
        return vanilla || DeathRetention.of(victim) != DeathRetention.NONE;
    }
}
