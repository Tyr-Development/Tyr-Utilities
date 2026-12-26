package io.github.heatwaveqc.tyr.utilities;

import java.nio.file.Path;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.ModConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class DropMergingTest {
    @Test void expandsOnlySelectedAxesFromTheItemBounds(@TempDir Path directory) {
        var item = new ItemStack(Items.COBBLESTONE);
        var bounds = new AABB(4, 10, -2, 4.25, 10.25, -1.75);
        var vanilla = bounds.inflate(0.5, 0, 0.5);
        boolean load = !DropMerging.SPEC.isLoaded();
        if (load) ConfigTracker.INSTANCE.loadConfigs(ModConfig.Type.SERVER, directory);
        boolean enabled = DropMerging.ENABLED.get();
        boolean vertical = DropMerging.CHECK_Y.get();
        double radius = DropMerging.RADIUS.get();
        try {
            assertFalse(DropMerging.ENABLED.getDefault());
            DropMerging.ENABLED.set(false);
            assertEquals(vanilla, DropMerging.searchBox(item, vanilla));

            DropMerging.ENABLED.set(true);
            DropMerging.RADIUS.set(2.0);
            DropMerging.CHECK_Y.set(false);
            assertEquals(bounds.inflate(2, 0, 2), DropMerging.searchBox(item, vanilla));
            DropMerging.CHECK_Y.set(true);
            assertEquals(bounds.inflate(2), DropMerging.searchBox(item, vanilla));
            DropMerging.RADIUS.set(0.5);
            DropMerging.CHECK_Y.set(false);
            assertEquals(vanilla, DropMerging.searchBox(item, vanilla));
        } finally {
            DropMerging.ENABLED.set(enabled);
            DropMerging.RADIUS.set(radius);
            DropMerging.CHECK_Y.set(vertical);
            if (load) ConfigTracker.INSTANCE.unloadConfigs(ModConfig.Type.SERVER);
        }
    }
}
