package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import vazkii.akashictome.MorphingHandler;

@Mixin(value = MorphingHandler.class, remap = false)
abstract class AkashicBookIsolationMixin {
    // Local 8 is the selected manual in 1.8-30. Native removal needs the original
    // reference. All subsequent writes and the eventual drop need a private stack.
    @ModifyVariable(method = "makeMorphedStack(Lnet/minecraft/world/item/ItemStack;Ljava/lang/String;Z)Lnet/minecraft/world/item/ItemStack;",
            index = 8, require = 1, allow = 1,
            at = @At(value = "INVOKE", shift = At.Shift.AFTER,
                    target = "Lvazkii/akashictome/data_components/ToolContentComponent$Mutable;remove(Lnet/minecraft/world/item/ItemStack;)V"))
    private static ItemStack tyr$detachSelectedBook(ItemStack selected) {
        return CompatibilityConfig.akashicBookIsolation() ? selected.copy() : selected;
    }
}
