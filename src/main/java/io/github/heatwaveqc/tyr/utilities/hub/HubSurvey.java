package io.github.heatwaveqc.tyr.utilities.hub;

import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;

/** One shared server-thread survey. No synchronous generation, persistent tickets or per-player jobs. */
final class HubSurvey {
    private static final TicketType<ChunkPos> PROBE = TicketType.create("tyr_hub",
        Comparator.comparingLong((ChunkPos p) -> p.toLong()), 240);
    private static final int[] OFFSETS = {0, -2, 2, -4, -3, 3, -1, 1};
    private final WelcomeHub hub;
    private final ServerLevel level;
    private final HubData data;
    private final HubOptions limits;
    private final List<HallPlan.Sample> sites;
    private int band, cell, y, wait;
    private ChunkPos ticket;
    private boolean underground;
    private boolean done;
    private record Candidate(BlockPos pos, int depth) {}
    private final java.util.Map<String,Candidate> best = new java.util.LinkedHashMap<>();
    private boolean draining;

    HubSurvey(WelcomeHub hub) {
        this.hub = hub;
        level = hub.level;
        data = hub.data;
        limits = hub.options;
        sites = HallPlan.survey(limits.rings(),limits.strideChunks());
    }

    void close() {
        if (ticket != null) level.getChunkSource().removeRegionTicket(PROBE,ticket,0,ticket);
        ticket = null;
        wait = 0;
        best.clear();
        draining = false;
    }

    private void next() {
        close();
        data.frontier++;
        data.setDirty();
        band = cell = 0;
    }

    void suspend() {
        close();
        band = cell = 0;
    }

    void retry() {
        close();
        done = false;
        data.frontier = data.chunks = band = cell = 0;
        data.setDirty();
    }

    void tick() {
        if (done) return;
        long start = System.nanoTime();
        long budget = limits.microsPerTick()*1000L;
        for (int i = 0; i < limits.probesPerTick() && System.nanoTime()-start < budget; i++) {
            if (data.roster.size() == data.destinations.size() || data.frontier >= sites.size()
                    || (ticket == null && data.chunks >= limits.maxChunks())) {
                close();
                done = true;
                hub.finished();
                break;
            }
            if (ticket == null) {
                if (sample()) break;
            } else {
                if (i == 0 && ++wait >= 200) {
                    data.timeouts++;
                    next();
                    break;
                }
                if (level.getChunkSource().getChunkNow(ticket.x,ticket.z) == null) {
                    break;
                }
                if (draining) {
                    if (!best.isEmpty()) {
                        String id = best.keySet().iterator().next();
                        var p = best.remove(id).pos();
                        if (Landing.safe(level,p,id,hub.cave(id),true)) hub.accept(id,p);
                        break;
                    }
                    draining = false;
                    if (!underground && hub.needsCave()) {
                        underground = true;
                        cell = 0;
                    } else next();
                } else inspect();
            }
        }
        long elapsed = System.nanoTime()-start;
        data.workNanos += elapsed;
        data.maxNanos = Math.max(data.maxNanos,elapsed);
    }

    /** Iterate a true vertical column, starting with common sea-level candidates. */
    private boolean sample() {
        HallPlan.Sample site = sites.get(data.frontier);
        ChunkPos chunk = new ChunkPos((data.center.getX()>>4)+site.x(),(data.center.getZ()>>4)+site.z());
        int probeY = band == 0 ? level.getSeaLevel() : level.getMinBuildHeight() + 8 + (band-1)*16;
        if (probeY >= level.getMaxBuildHeight() || !level.getWorldBorder().isWithinBounds(chunk.getMiddleBlockPosition(probeY))) {
            next();
            return false;
        }
        band++;
        var source = level.getChunkSource();
        var biome = source.getGenerator().getBiomeSource().getNoiseBiome(
            QuartPos.fromBlock(chunk.getMiddleBlockX()),QuartPos.fromBlock(probeY),
            QuartPos.fromBlock(chunk.getMiddleBlockZ()),source.randomState().sampler());
        data.probes++;
        String id = biome.unwrapKey().orElseThrow().location().toString();
        if (!hub.needed(id) && !(Landing.WARM.equals(id) && hub.needed(Landing.COAST))) return false;
        ticket = chunk;
        source.addRegionTicket(PROBE,chunk,0,chunk);
        data.chunks++;
        data.setDirty();
        y = level.getMaxBuildHeight();
        underground = false;
        return true;
    }

    /** Search interior first. Include neighboring dry coast, then actual subterranean air pockets. */
    private void inspect() {
        int width = underground ? 3 : OFFSETS.length;
        int x = ticket.getMiddleBlockX() + OFFSETS[cell % width];
        int z = ticket.getMiddleBlockZ() + OFFSETS[cell / width];
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE,x,z);
        if (!underground) y = top;
        else if (y >= top) y = top-3;
        BlockPos p = new BlockPos(x,y,z);
        data.probes++;
        if (y > level.getMinBuildHeight() && y+1 < level.getMaxBuildHeight() && Landing.clear(level,p)) {
            String id = Landing.biome(level,p);
            if (hub.needed(id) && hub.cave(id) == underground && Landing.safe(level,p,id,underground,true)) {
                int depth = Landing.depth(p, underground, test -> test.getY() >= level.getMinBuildHeight() &&
                    test.getY() < level.getMaxBuildHeight() && id.equals(Landing.biome(level,test)));
                var previous = best.get(id);
                if (previous == null || previous.depth() < depth) best.put(id,new Candidate(p,depth));
            } else if (!underground && hub.needed(Landing.COAST) && Landing.safe(level,p,Landing.COAST,false,true)) {
                best.putIfAbsent(Landing.COAST,new Candidate(p,0));
            }
        }
        if (!underground || --y <= level.getMinBuildHeight()) {
            cell++;
            y = level.getMaxBuildHeight();
            if (cell >= width*width) draining = true;
        }
    }
}
