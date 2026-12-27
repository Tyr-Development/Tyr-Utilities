package io.github.heatwaveqc.tyr.utilities.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import io.github.heatwaveqc.tyr.utilities.client.ClientUtilities;
import io.github.heatwaveqc.tyr.utilities.client.FoliageTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keep the type check and cast on the same pick without changing use, pick-block or the HUD. */
@Mixin(Minecraft.class)
abstract class FoliageAttackMixin {
    @ModifyExpressionValue(method = {"startAttack", "continueAttack"}, at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/Minecraft;hitResult:Lnet/minecraft/world/phys/HitResult;"))
    private HitResult tyr$attackPick(HitResult hit, @Share("tyrPick") LocalRef<HitResult> pick) {
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK
                || !ClientUtilities.foliageAttacks()) return hit;
        if (pick.get() == null) pick.set(FoliageTarget.pick(block));
        return pick.get();
    }
}
