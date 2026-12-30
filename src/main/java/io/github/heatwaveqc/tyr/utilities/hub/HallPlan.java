package io.github.heatwaveqc.tyr.utilities.hub;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Deterministic allocation of shared-pillar bays. The first two galleries reserve vanilla space. */
record HallPlan(int radius, List<Bay> bays) {
    static final int[] FLOORS = {0, 7, 16, 26, 36};
    static final int ROOF = 45;

    record Bay(String id, int x, int floor, int z, int inwardX, int inwardZ) {}

    static HallPlan create(List<String> ids, int maxRadius) {
        var vanilla = ids.stream().filter(id -> id.startsWith("minecraft:")).sorted().toList();
        var others = ids.stream().filter(id -> !id.startsWith("minecraft:")).sorted().toList();
        for (int radius = 8; radius <= maxRadius; radius++) {
            // r=8 gives 28+28 vanilla, 24+20+16 modded. Never omit a biome.
            if (vanilla.size() > 8 * (radius - 1) || others.size() > 12 * (radius - 3)) continue;
            List<Bay> bays = new ArrayList<>(ids.size());
            int v = 0, m = 0;
            for (int i = 0; i < FLOORS.length; i++) {
                int edge = radius - Math.max(0, i - 1) - 1;
                for (int side = 0; side < 4; side++) {
                    int dx = side == 0 ? 1 : side == 2 ? -1 : 0;
                    int dz = side == 1 ? 1 : side == 3 ? -1 : 0;
                    for (int p = 1-edge; p < edge; p += 2) {
                        if (i < 2 ? v >= vanilla.size() : m >= others.size()) break;
                        String id = i < 2 ? vanilla.get(v++) : others.get(m++);
                        bays.add(new Bay(id, -dx*edge + dz*p, FLOORS[i], -dz*edge - dx*p, dx, dz));
                    }
                }
            }
            return new HallPlan(radius, List.copyOf(bays));
        }
        throw new IllegalArgumentException("No complete layout for " + ids.size() + " destinations");
    }

    record Sample(int x, int z) {
        int distanceSquared() { return x*x + z*z; }
    }

    /** No biome queries here. Probe one representative column per grid cell in distance order. */
    static List<Sample> survey(int rings, int stride) {
        List<Sample> sites = new ArrayList<>();
        for (int x = -rings; x <= rings; x++) {
            for (int z = -rings; z <= rings; z++) {
                if (x*x + z*z <= rings*rings && (x != 0 || z != 0))
                    sites.add(new Sample(x*stride, z*stride));
            }
        }
        sites.sort(Comparator.comparingInt(Sample::distanceSquared));
        return sites;
    }
}
