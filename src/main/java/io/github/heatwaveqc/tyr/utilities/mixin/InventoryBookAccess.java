package io.github.heatwaveqc.tyr.utilities.mixin;

import net.minecraft.client.gui.components.Button;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.zeith.improvableskills.proxy.ISClient;

/** Read the current inventory shortcut by identity, including after screen changes. */
@Mixin(value = ISClient.class, remap = false)
public interface InventoryBookAccess {
    @Accessor(value = "openSkills", remap = false)
    Button tyr$getBookButton();
}
