package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.zeith.improvableskills.ImprovableSkills;
import org.zeith.improvableskills.client.gui.base.GuiCustomButton;

/** Keep the click target live. ISClient.renderInventory draws the visible book separately. */
@Mixin(value = GuiCustomButton.class, remap = false)
abstract class InventoryBookDrawMixin {
    @Inject(method = "renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void tyr$skipInvisibleBookDraw(CallbackInfo ci) {
        if (!CompatibilityConfig.inventoryBookFix()) return;
        // Drawing the empty label flushes other widgets' queued text at zero opacity.
        Object proxy = ImprovableSkills.PROXY;
        if (proxy instanceof InventoryBookAccess access && access.tyr$getBookButton() == (Object) this) {
            ci.cancel();
        }
    }
}
