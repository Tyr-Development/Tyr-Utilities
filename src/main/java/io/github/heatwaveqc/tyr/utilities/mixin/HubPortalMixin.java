package io.github.heatwaveqc.tyr.utilities.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.utilities.hub.WelcomeHub;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Check the dispatch itself, including queued players and direct projectile/entity warps. */
@Pseudo
@Mixin(targets="com.hollingsworth.arsnouveau.common.block.tile.PortalTile", remap=false)
abstract class HubPortalMixin {
    @WrapOperation(method={"warp","tick"}, require=2, at=@At(value="INVOKE",
        target="Lcom/hollingsworth/arsnouveau/common/block/tile/PortalTile;teleportEntityTo(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/Vec2;)Lnet/minecraft/world/entity/Entity;"))
    private Entity tyr$verified(Entity entity, Level target, BlockPos pos, Vec2 rotation, Operation<Entity> original) {
        BlockEntity tile = (BlockEntity)(Object)this;
        BlockPos safe = WelcomeHub.route(tile.getLevel(),tile.getBlockPos(),entity,target,pos);
        return safe == null ? null : original.call(entity,target,safe,rotation);
    }
}
