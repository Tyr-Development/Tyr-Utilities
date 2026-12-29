package io.github.heatwaveqc.tyr.utilities.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "vazkii.psi.common.block.tile.TileCADAssembler", remap = false)
abstract class PsiAssemblerOutputMixin {
    // Both menus restore saved items without placement checks. Use Psi's empty-result
    // path on cache miss so the player can recover misplaced items without crafting.
    @ModifyExpressionValue(method = "getCachedCAD", require = 1, allow = 1,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z"))
    private boolean tyr$missingOrInvalidComponents(boolean assemblyEmpty) {
        if (assemblyEmpty || !CompatibilityConfig.psiAssembler()) return assemblyEmpty;
        Container assembler = (Container) (Object) this;
        for (int slot = 1; slot < assembler.getContainerSize(); slot++) {
            if (!assembler.canPlaceItem(slot, assembler.getItem(slot))) return true;
        }
        return false;
    }
}
