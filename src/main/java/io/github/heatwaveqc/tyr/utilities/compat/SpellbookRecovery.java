package io.github.heatwaveqc.tyr.utilities.compat;

import java.util.function.IntConsumer;
import java.util.function.IntPredicate;

/** Select one live equipment slot without retaining any player or grave state. */
public final class SpellbookRecovery {
    private SpellbookRecovery() {}

    /** Corail 9.5.6 provides no original Curio index. Grave inventory indices
     * must never be treated as equipment indices. */
    public static boolean place(int slots, IntPredicate available, IntPredicate canEquip, IntConsumer equip) {
        for (int index = 0; index < slots; index++) {
            if (!available.test(index) || !canEquip.test(index)) continue;
            // canEquip dispatches a third-party event. Recheck capacity, activity and
            // occupancy before the write, without posting that event a second time.
            if (!available.test(index)) continue;
            equip.accept(index);
            return true;
        }
        return false;
    }
}
