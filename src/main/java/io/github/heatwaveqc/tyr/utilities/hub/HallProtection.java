package io.github.heatwaveqc.tyr.utilities.hub;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Veto interactions before consumption or loot. The world write guard covers fire, fluids and machines. */
@EventBusSubscriber(modid="tmm_safe_spawn")
public final class HallProtection {
    private HallProtection() {}

    @SubscribeEvent
    public static void blockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level && WelcomeHub.veto(level,event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void drops(BlockDropsEvent event) {
        if (WelcomeHub.veto(event.getLevel(),event.getPos())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.RightClickBlock event) {
        var hub = WelcomeHub.active;
        if (hub != null && hub.level == event.getLevel() && hub.inside(event.getPos())) {
            String message = hub.sign(event.getPos());
            if (message != null) event.getEntity().displayClientMessage(net.minecraft.network.chat.Component.literal(message),true);
        }
        if (WelcomeHub.veto(event.getLevel(),event.getPos()) ||
            (event.getFace() != null && WelcomeHub.veto(event.getLevel(),event.getPos().relative(event.getFace()))))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void explosion(ExplosionEvent.Detonate event) {
        var hub = WelcomeHub.active;
        if (hub != null && hub.level == event.getLevel()) event.getAffectedBlocks().removeIf(hub::protectedAt);
    }

    @SubscribeEvent
    public static void piston(PistonEvent.Pre event) {
        var hub = WelcomeHub.active;
        if (hub == null || hub.level != event.getLevel()) return;
        var piston = event.getPos();
        var center = hub.data.center;
        int reach = hub.data.radius+14;
        if (Math.abs(center.getX()-piston.getX()) > reach || Math.abs(center.getZ()-piston.getZ()) > reach ||
            piston.getY() < center.getY()-14 || piston.getY() > center.getY()+HallPlan.ROOF+17) return;
        var helper = event.getStructureHelper();
        if (hub.protectedAt(event.getFaceOffsetPos()) || helper != null && helper.resolve() &&
                (helper.getToDestroy().stream().anyMatch(hub::protectedAt) ||
                 helper.getToPush().stream().anyMatch(pos -> hub.protectedAt(pos) ||
                    hub.protectedAt(pos.relative(helper.getPushDirection()))))) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void spawn(EntityJoinLevelEvent event) {
        var hub = WelcomeHub.active;
        if (hub != null && hub.level == event.getLevel() && !event.loadedFromDisk() &&
                event.getEntity() instanceof Enemy && hub.inside(event.getEntity().blockPosition())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void entry(EntityTickEvent.Post event) {
        var hub = WelcomeHub.active;
        if (hub == null || !(event.getEntity() instanceof Enemy) || event.getEntity().level() != hub.level) return;
        var e = event.getEntity();
        if (hub.inside(e.blockPosition()) && !hub.inside(BlockPos.containing(e.xo,e.yo,e.zo))) {
            e.setPos(e.xo,e.yo,e.zo);
            e.setDeltaMovement(0,0,0);
        }
    }

    @SubscribeEvent
    public static void shelter(LivingIncomingDamageEvent event) {
        var hub = WelcomeHub.active;
        if (hub == null || !(event.getEntity() instanceof Player player) || player.level() != hub.level ||
            !hub.inside(player.blockPosition())) return;
        var source = event.getSource();
        if (source.getEntity() instanceof Enemy || source.is(DamageTypeTags.IS_FALL) ||
                source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_EXPLOSION) ||
                source.is(DamageTypes.FREEZE) || source.is(DamageTypes.LIGHTNING_BOLT))
            event.setCanceled(true);
    }
}
