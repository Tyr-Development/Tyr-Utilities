package io.github.heatwaveqc.tyr.utilities.client;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Substitute only the attack pick. Minecraft still owns the swing, attack packet and held mining. */
public final class FoliageTarget {
    private FoliageTarget() {}

    public static HitResult pick(BlockHitResult hit) {
        var game = Minecraft.getInstance();
        var player = game.player;
        if (player == null || player.isSpectator() || game.getCameraEntity() != player) return hit;
        var level = player.level();
        var pos = hit.getBlockPos();
        var state = level.getBlockState(pos);
        if (!state.is(BlockTags.SWORD_EFFICIENT) || !state.getFluidState().isEmpty()
                || !state.getCollisionShape(level, pos).isEmpty()) return hit;

        double reach = player.entityInteractionRange();
        if (reach <= 0) return hit;
        var eye = player.getEyePosition();
        var ray = player.getViewVector(1).scale(reach);
        var target = ProjectileUtil.getEntityHitResult(player, eye, eye.add(ray),
                player.getBoundingBox().expandTowards(ray).inflate(1),
                e -> e.isAlive() && e.isPickable() && !e.isSpectator(), reach * reach);
        if (target == null || !target.getEntity().isAttackable()) return hit;
        return clear(level, eye, target.getLocation(), CollisionContext.of(player)) ? target : hit;
    }

    static boolean clear(BlockGetter level, Vec3 eye, Vec3 target, CollisionContext context) {
        return level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, context)).getType() == HitResult.Type.MISS;
    }
}
