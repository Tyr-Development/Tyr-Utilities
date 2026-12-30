package io.github.heatwaveqc.tyr.utilities.hub;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class HubTest {
    private static List<String> roster(int vanilla, int mod) {
        var ids = new ArrayList<String>();
        IntStream.range(0,vanilla).forEach(i -> ids.add("minecraft:variant"+i));
        IntStream.range(0,mod).forEach(i -> ids.add("thirdparty:cave"+i));
        return ids;
    }

    @Test void completeRosterStableAcrossRegistryOrder() {
        var ids = roster(56,60);
        HallPlan plan = HallPlan.create(ids,8);
        assertEquals(116,plan.bays().size());
        Collections.reverse(ids);
        assertEquals(plan,HallPlan.create(ids,8));
        var unique = new HashSet<BlockPos>();
        var labels = new HashSet<BlockPos>();
        for (var b : plan.bays()) {
            assertEquals(b.id().startsWith("minecraft:"),b.floor() < 16);
            BlockPos feet = WelcomeHall.feet(BlockPos.ZERO,b);
            assertTrue(unique.add(feet));
            assertTrue(labels.add(feet.above(3)));
            assertTrue(Math.max(Math.abs(b.x()),Math.abs(b.z())) >= 4);
            assertTrue(Math.abs(b.inwardX()) + Math.abs(b.inwardZ()) == 1);
        }
        for (var b : plan.bays()) {
            BlockPos feet = WelcomeHall.feet(BlockPos.ZERO,b);
            for (int side : new int[]{-1,1})
                assertFalse(unique.contains(feet.offset(b.inwardZ()*side,0,b.inwardX()*side)));
        }
    }

    @Test void expandsOnlyOnOverflowAndNeverDiscards() {
        assertEquals(8,HallPlan.create(roster(54,40),10).radius());
        assertEquals(9,HallPlan.create(roster(57,60),10).radius());
        assertEquals(9,HallPlan.create(roster(56,61),10).radius());
        assertThrows(IllegalArgumentException.class, () -> HallPlan.create(roster(56,61),8));
    }

    @Test void deterministicBoundedDistanceOrder() {
        var sites = HallPlan.survey(8,3);
        assertEquals(196,sites.size());
        assertEquals(sites.size(),new HashSet<>(sites).size());
        assertEquals(sites,HallPlan.survey(8,3));
        int prior = 1;
        for (var site : sites) {
            assertTrue(site.distanceSquared() >= prior);
            assertTrue(site.distanceSquared() <= 24*24);
            prior = site.distanceSquared();
        }
    }

    @Test void preferLocalInteriorAndIncludeCaveCeiling() {
        var center = new BlockPos(8,-20,8);
        assertEquals(5,Landing.depth(center,false, p -> true));
        assertEquals(2,Landing.depth(center,false, p -> p.getX() <= 10));
        assertEquals(1,Landing.depth(center,true, p -> p.getY() < -18));
        assertEquals(5,Landing.depth(center,false, p -> p.getY() < -18));
        for (int x = 4; x <= 11; x++) {
            Landing.depth(new BlockPos(x,-48,8), true, test -> {
                assertTrue(test.getX() >= 2 && test.getX() <= 13);
                return true;
            });
        }
    }

    @Test void savedCheckpointRetainsCaveAndPlatformWithoutTickets() {
        var data = new HubData();
        data.center = new BlockPos(3,126,-234);
        data.roster = List.of("test:cave","minecraft:ocean","test:unresolved");
        data.frontier = 34;
        data.chunks = 27;
        data.seed = 19;
        data.generator = "test";
        data.radius = 8;
        data.destinations.put("test:cave", new BlockPos(44,-48,232));
        data.destinations.put("minecraft:ocean", new BlockPos(583,63,410));
        data.platforms.add("minecraft:ocean");
        var restored = HubData.FACTORY.deserializer().apply(data.save(new CompoundTag(),null),null);
        assertEquals(data.center,restored.center);
        assertEquals(data.roster,restored.roster);
        assertEquals(data.destinations,restored.destinations);
        assertEquals(data.platforms,restored.platforms);
        assertEquals(34,restored.frontier);
        assertEquals(27,restored.chunks);
        assertEquals(19,restored.seed);
        assertEquals("test",restored.generator);
    }
}
