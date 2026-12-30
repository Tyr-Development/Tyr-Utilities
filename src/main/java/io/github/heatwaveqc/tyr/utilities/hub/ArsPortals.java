package io.github.heatwaveqc.tyr.utilities.hub;

import com.hollingsworth.arsnouveau.common.block.PortalBlock;
import com.hollingsworth.arsnouveau.common.items.data.WarpScrollData;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec2;

/** Loaded only with the audited Ars version. A saved tile alone can never route beyond its own frame. */
final class ArsPortals {
    private ArsPortals() {}

    static boolean enabled() {
        return com.hollingsworth.arsnouveau.setup.config.ServerConfig.ENABLE_WARP_PORTALS.get();
    }

    static boolean activate(ServerLevel level, BlockPos feet, String id) {
        if (!(BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ars_nouveau:portal")) instanceof PortalBlock portal))
            return false;
        if (level.getBlockState(feet).is(portal) && level.getBlockState(feet.above()).is(portal))
            return true;
        if (!level.getBlockState(feet).isAir() || !level.getBlockState(feet.above()).isAir()) return false;
        var self = new WarpScrollData(Optional.of(feet), level.dimension().location().toString(), Vec2.ZERO, false);
        return portal.trySpawnPortal(level, feet, self, id)
            && level.getBlockState(feet).is(portal) && level.getBlockState(feet.above()).is(portal);
    }
}
