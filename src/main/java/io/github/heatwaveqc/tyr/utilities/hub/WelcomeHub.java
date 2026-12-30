package io.github.heatwaveqc.tyr.utilities.hub;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/** Owns a single Overworld hub, created only when native initial spawn selection ran this session. */
@EventBusSubscriber(modid="tmm_safe_spawn")
public final class WelcomeHub {
    private static final Logger LOG = LogUtils.getLogger();
    static volatile WelcomeHub active;
    private static ServerLevel fresh;
    final ServerLevel level;
    final HubOptions options;
    final HubData data;
    private final HubSurvey survey;
    private final Map<BlockPos, String> doors = new HashMap<>();
    private final Map<String, HallPlan.Bay> bays = new HashMap<>();
    private final Set<String> caves;
    private final Set<BlockPos> platforms = new HashSet<>();
    private final Set<String> offline = new HashSet<>();
    private long lastLoad = -100;
    private String installing;

    private WelcomeHub(ServerLevel level, HubOptions options, HallPlan plan, HubData data, Set<String> caves) {
        this.level = level;
        this.options = options;
        this.caves = Set.copyOf(caves);
        this.data = data;
        for (var bay : plan.bays()) {
            var feet = WelcomeHall.feet(data.center,bay);
            doors.put(feet,bay.id());
            doors.put(feet.above(),bay.id());
            bays.put(bay.id(),bay);
        }
        for (String id : data.platforms) {
            BlockPos pos = data.destinations.get(id);
            if (pos != null) platforms.add(pos.below());
        }
        survey = new HubSurvey(this);
    }

    @SubscribeEvent
    public static void markCreation(LevelEvent.CreateSpawnPosition event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD &&
                !event.getSettings().isInitialized()) fresh = level;
    }

    @SubscribeEvent
    public static void started(ServerStartedEvent event) {
        var level = event.getServer().overworld();
        boolean creating = fresh == level;
        fresh = null;
        try {
            var options = HubOptions.read();
            if (options == null) return;
            if (!ModList.get().getModContainerById("ars_nouveau")
                    .map(mod -> "5.14.0".equals(mod.getModInfo().getVersion().toString())).orElse(false)
                    || !ArsPortals.enabled()) {
                LOG.warn("Welcome hall requires enabled Ars Nouveau 5.14.0 warp portals");
                return;
            }
            var store = level.getDataStorage();
            var data = store.get(HubData.FACTORY,HubData.KEY);
            if (data == null && !creating) {
                LOG.info("Existing world without a welcome hall. No migration performed.");
                return;
            }
            var generator = level.getChunkSource().getGenerator();
            var source = generator.getBiomeSource();
            String key = generator.getClass().getName() + "/" + source.getClass().getName() + "/"
                + level.getMinBuildHeight() + "/" + level.getMaxBuildHeight() + "/" + level.getSeaLevel()
                + "/" + options.rings() + "/" + options.strideChunks();
            Set<String> caves = new HashSet<>(options.caves());
            List<String> ids = new ArrayList<>();
            for (var biome : source.possibleBiomes()) {
                var id = biome.unwrapKey().orElseThrow().location().toString();
                ids.add(id);
                if (biome.is(net.neoforged.neoforge.common.Tags.Biomes.IS_CAVE) ||
                        biome.is(net.neoforged.neoforge.common.Tags.Biomes.IS_UNDERGROUND)) caves.add(id);
            }
            key += "/" + caves.stream().sorted().toList();
            if (ids.isEmpty()) throw new IllegalStateException("Empty effective Overworld biome roster");
            if (ids.contains(Landing.WARM)) ids.add(Landing.COAST);
            ids.sort(String::compareTo);
            var plan = HallPlan.create(ids,options.maxRadius());
            if (data == null) {
                BlockPos center = WelcomeHall.anchor(level,plan.radius());
                WelcomeHall.build(level,center,plan,options);
                data = new HubData();
                data.center = center;
                data.generator = key;
                data.seed = level.getSeed();
                data.radius = plan.radius();
                data.roster = List.copyOf(ids);
                store.set(HubData.KEY,data);
                data.setDirty();
                level.setDefaultSpawnPos(center.above(),0F);
            } else if (data.seed != level.getSeed() || !key.equals(data.generator) ||
                    !ids.equals(data.roster) || plan.radius() != data.radius) {
                LOG.error("Welcome hall source, grid or roster changed. Routing held for administrator review.");
                return;
            }
            active = new WelcomeHub(level,options,plan,data,caves);
            LOG.info("Welcome hall at {}, {} doors. {}", data.center, ids.size(), active.summary());
        } catch (IOException | RuntimeException | LinkageError failure) {
            LOG.error("Welcome hall unavailable. Retaining existing spawn.", failure);
        }
    }

    private boolean loaded() {
        return level.hasChunksAt(data.center.offset(-data.radius,0,-data.radius), data.center.offset(data.radius,0,data.radius));
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        var hub = active;
        if (hub == null || event.getServer() != hub.level.getServer()) return;
        if (!hub.loaded()) {
            hub.survey.suspend();
            return;
        }
        hub.survey.tick();
    }

    @SubscribeEvent
    public static void stop(ServerStoppingEvent event) {
        fresh = null;
        if (active != null) active.survey.close();
        active = null;
    }

    boolean needed(String id) { return bays.containsKey(id) && !data.destinations.containsKey(id); }
    boolean cave(String id) { return caves.contains(id); }
    boolean needsCave() { return caves.stream().anyMatch(this::needed); }

    String sign(BlockPos pos) {
        var id = doors.get(pos.below(3));
        if (id == null) return null;
        if (offline.contains(id)) return id + " · frame fault";
        return id + (needed(id) ? " · still searching or outside search limit" : " · ready, one way");
    }

    private boolean activate(String id) {
        var bay = bays.get(id);
        installing = id;
        try {
            boolean ok = ArsPortals.activate(level,WelcomeHall.feet(data.center,bay),id);
            if (ok) offline.remove(id);
            else offline.add(id);
            WelcomeHall.label(level,data.center,bay,ok ? "Ready" : "Frame fault");
            return ok;
        } finally {
            installing = null;
        }
    }

    boolean accept(String id, BlockPos pos) {
        if (inside(pos) || !needed(id)) return false;
        if (Landing.ocean(level,pos) && !cave(id)) {
            if (!level.setBlock(pos.below(),Blocks.BEDROCK.defaultBlockState(),18)) return false;
            platforms.add(pos.below());
            data.platforms.add(id);
        }
        data.destinations.put(id,pos.immutable());
        data.setDirty();
        activate(id);
        LOG.info("Welcome hall {} verified at {} ({} m)",id,pos,distance(pos));
        return true;
    }

    private int distance(BlockPos pos) {
        return (int)Math.round(Math.hypot(pos.getX()-data.center.getX(),pos.getZ()-data.center.getZ()));
    }

    private String summary() {
        return "Overworld " + data.destinations.size() + "/" + data.roster.size() + " verified, " +
            data.frontier + " columns, " + data.probes + " probes, " + data.chunks + " chunk requests, " + data.timeouts + " timeouts (use /tyrhub retry), " +
            data.workNanos/1000000 + " ms total, " + data.maxNanos/1000 + " µs peak survey tick";
    }

    void finished() {
        for (var bay : bays.values()) {
            if (needed(bay.id())) WelcomeHall.label(level,data.center,bay,"Search limit");
        }
        LOG.info("Welcome hall search stopped. {}",summary());
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tyrhub").requires(s -> s.hasPermission(2))
            .then(Commands.literal("status").executes(ctx -> {
                var hub = active;
                if (hub == null) { ctx.getSource().sendFailure(Component.literal("No active welcome hall")); return 0; }
                ctx.getSource().sendSuccess(() -> Component.literal(hub.summary()),false);
                for (String id : hub.data.roster) {
                    var pos = hub.data.destinations.get(id);
                    String result = pos == null ? "unresolved" : pos.toShortString()+" ("+hub.distance(pos)+" m)";
                    ctx.getSource().sendSuccess(() -> Component.literal(id+" · "+result+(hub.offline.contains(id)?" frame fault":"")),false);
                }
                return 1;
            }))
            .then(Commands.literal("retry").executes(ctx -> {
                var hub = active;
                if (hub == null || !hub.loaded()) {
                    ctx.getSource().sendFailure(Component.literal("Load the welcome hall first"));
                    return 0;
                }
                for (var bay : hub.bays.values()) {
                    if (hub.needed(bay.id())) WelcomeHall.label(hub.level,hub.data.center,bay,"Searching");
                    else hub.activate(bay.id());
                }
                hub.survey.retry();
                ctx.getSource().sendSuccess(() -> Component.literal("Retrying unresolved doors. Verified landings retained."),true);
                return 1;
            })));
    }

    boolean inside(BlockPos pos) {
        int y = pos.getY()-data.center.getY();
        if (y < 0 || y > HallPlan.ROOF+3) return false;
        int r = data.radius - (y <= 16 ? 0 : y <= 26 ? 1 : y <= 36 ? 2 : 3);
        return Math.abs(pos.getX()-data.center.getX()) <= r && Math.abs(pos.getZ()-data.center.getZ()) <= r;
    }

    boolean protectedAt(BlockPos pos) { return inside(pos) || platforms.contains(pos); }

    public static boolean veto(Level level, BlockPos pos) {
        var hub = active;
        return hub != null && level == hub.level && hub.protectedAt(pos)
            && (hub.installing == null || !hub.installing.equals(hub.doors.get(pos)));
    }

    private boolean arrivalSafe() {
        var p = data.center.above();
        return level.getSharedSpawnPos().equals(p) && level.getWorldBorder().isWithinBounds(p)
            && level.getBlockState(data.center).isSolid() && Landing.clear(level,p);
    }

    public static void firstArrival(ServerPlayer player) {
        var hub = active;
        if (hub != null && player.level() == hub.level && !(player instanceof FakePlayer) && hub.arrivalSafe())
            player.setPos(Vec3.atBottomCenterOf(hub.data.center.above()));
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void respawn(PlayerRespawnPositionEvent event) {
        var hub = active;
        var transition = event.getDimensionTransition();
        if (hub == null || !(event.getEntity() instanceof ServerPlayer player)
            || transition != event.getOriginalDimensionTransition() || transition.newLevel() != hub.level
            || (player.getRespawnPosition() != null && !transition.missingRespawnBlock())
            || !hub.arrivalSafe()) return;
        event.setDimensionTransition(new DimensionTransition(hub.level, Vec3.atBottomCenterOf(hub.data.center.above()),
            Vec3.ZERO,transition.yRot(),transition.xRot(),transition.missingRespawnBlock(),transition.postDimensionTransition()));
    }

    /** A null result refuses this call. Non-hub tiles always retain their original destination. */
    public static BlockPos route(Level source, BlockPos tile, Entity entity, Level target, BlockPos original) {
        var hub = active;
        if (hub == null || source != hub.level || !hub.doors.containsKey(tile)) return original;
        if (!(entity instanceof ServerPlayer player) || player instanceof FakePlayer || !player.isAlive() ||
                player.level() != source || player.isPassenger() || player.isVehicle() || target != source ||
                !player.canUsePortal(false) || !player.getBoundingBox().intersects(new net.minecraft.world.phys.AABB(tile))
                || !ArsPortals.enabled()) return null;
        String id = hub.doors.get(tile);
        var pos = hub.data.destinations.get(id);
        if (pos == null || hub.offline.contains(id) || hub.inside(pos)) return null;
        ChunkPos chunk = new ChunkPos(pos);
        if (hub.level.getChunkSource().getChunkNow(chunk.x,chunk.z) == null) {
            long now = hub.level.getGameTime();
            if (now-hub.lastLoad >= 20) {
                hub.lastLoad = now;
                hub.level.getChunkSource().addRegionTicket(TicketType.PORTAL, chunk, 0, pos);
                player.displayClientMessage(Component.literal("Preparing " + id + ". Stay here or step back to cancel."),true);
            }
            return null;
        }
        if (!Landing.safe(hub.level,pos,id,hub.cave(id),false) ||
                !hub.level.noCollision(player,player.getBoundingBox().move(Vec3.atBottomCenterOf(pos).subtract(player.position())))) {
            if (player.tickCount%20 == 0)
                player.displayClientMessage(Component.literal("Unsafe landing for " + id + ". Clear the obstruction and retry."),true);
            return null;
        }
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
        return pos;
    }
}
