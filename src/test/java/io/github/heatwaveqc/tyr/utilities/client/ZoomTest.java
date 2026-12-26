package io.github.heatwaveqc.tyr.utilities.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ZoomTest {
    @Test void scalesExistingEffectsAndStopsAtBothEnds() {
        var zoom = new Zoom();
        float initial = zoom.modify(1);
        assertTrue(initial > 0 && initial < 1);
        assertEquals(initial * 1.2f, zoom.modify(1.2f), 0.0001f);

        zoom.scroll(0.5);
        assertTrue(zoom.modify(1) < initial);
        zoom.scroll(100);
        float closest = zoom.modify(1);
        assertTrue(closest > 0 && closest < initial);
        zoom.scroll(1);
        assertEquals(closest, zoom.modify(1));

        zoom.scroll(-100);
        float widest = zoom.modify(1);
        assertTrue(widest > initial && widest < 1);
        zoom.scroll(-1);
        assertEquals(widest, zoom.modify(1));
    }
}
