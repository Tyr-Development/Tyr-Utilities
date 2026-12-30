package io.github.heatwaveqc.tyr.utilities;
import net.neoforged.neoforge.common.ModConfigSpec;
/** Compatibility features; keep client and server common config aligned. */
public final class CompatibilityConfig {
    private CompatibilityConfig() {}
    private static final ModConfigSpec.BooleanValue CONDITIONAL_KEEP;
    public static boolean conditionalKeep() { return SPEC.isLoaded() && CONDITIONAL_KEEP.get(); }
    private static final ModConfigSpec.BooleanValue FEYSYTHIA;
    public static boolean feysythia() { return !SPEC.isLoaded() || FEYSYTHIA.get(); }

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue FLASK, QSHOP, STORAGE, GOETY, CHARM_RECIPE, CHARM_REPAIR, EVILCRAFT, RELIQUARY, INVENTORY_BOOK, PEARL_TICKETS, AKASHIC_COPY, CULTIST_LOOT, PASTEL_BRUSHING, SPELLBOOK_RECOVERY, SMART_KEEP_XP, PSI_ASSEMBLER;
    static {
        var b = new ModConfigSpec.Builder();
        FEYSYTHIA = b.comment("Craft Feysythia with a regular Fey Gem and stop after one fill on supported versions. Restart after changing.")
                .define("feysythia", true);
        CHARM_RECIPE = b.comment("Enable lossless single-effect Apotheosis potion charm crafting.").define("charmRecipe", false);
        CHARM_REPAIR = b.comment("Permit ProjectE Repair Talisman to repair valid damaged potion charms.").define("charmRepair", false);
        EVILCRAFT = b.comment("Apply the consumer-provided tmm:replication_blacklist to native EvilCraft spirit consumers; missing tag fails closed.").define("evilcraftCapture", false);
        RELIQUARY = b.comment("Apply native Apothic Spawners capture policy and Neo Vitae Foreman discriminator to Reliquary.").define("reliquaryCapture", false);
        GOETY = b.comment("Expose Goety's exact supported insertion-only Soul Absorber capability; restart after changing.").define("goetySoulAbsorber", false);
        STORAGE = b.comment("Protect item-embedded storage; pack tags define additional risky items.").define("storageSafety", false);
        FLASK = b.comment("Prevent single-bottle consumers from destroying multi-use Neo Vitae flasks.").define("flaskProtection", false);
        QSHOP = b.comment("Use live server registry access for the exact supported Q Shop codec.").define("qshopRegistryCodec", false);
        INVENTORY_BOOK = b.comment("Skip the transparent Improvable Skills inventory button draw to preserve queued tooltip text (client only).")
                .define("inventoryBookFix", false);
        PEARL_TICKETS = b.comment("Prevent VanillaBackport 1.2.2 ender pearls from force-loading chunks.")
                .define("disableBackportPearlTickets", false);
        AKASHIC_COPY = b.comment("Detach the selected Akashic Tome 1.8-30 book before morphing so previous equipment snapshots remain valid.")
                .define("akashicBookIsolation", false);
        CULTIST_LOOT = b.comment("Repair Cultist Base ominous spawner loot on the affected Discerning the Eldritch and Iron's Spells versions. Restart after changing.")
                .define("cultistOminousLoot", true);
        PASTEL_BRUSHING = b.comment("Restore Pastel 1.1.5.5 archaeology bonuses on completed brushes. Restart after changing.")
                .define("pastelBrushing", true);
        PSI_ASSEMBLER = b.comment("Check CAD components in supported Psi and PsiTweaks assemblers.")
                .define("psiAssembler", true);
        CONDITIONAL_KEEP = b.comment("Honor inventory and XP death predicates when Smart Keep is absent. Restart after changing.")
                .define("conditionalKeep", false);
        SMART_KEEP_XP = b.comment("Respect Smart Keep XP protection when Corail records death experience.")
                .define("smartKeepXp", true);
        SPELLBOOK_RECOVERY = b.comment("Recover tagged spellbooks into the first active, empty, eligible spellbook slot on supported Tombstone and Curios versions.")
                .define("spellbookRecovery", true);
        SPEC = b.build();
    }
    public static boolean psiAssembler() { return SPEC.isLoaded() && PSI_ASSEMBLER.get(); }
    public static boolean smartKeepXp() { return SPEC.isLoaded() && SMART_KEEP_XP.get(); }
    public static boolean spellbookRecovery() { return SPEC.isLoaded() && SPELLBOOK_RECOVERY.get(); }
    public static boolean pastelBrushing() { return !SPEC.isLoaded() || PASTEL_BRUSHING.get(); }
    public static boolean cultistOminousLoot() { return !SPEC.isLoaded() || CULTIST_LOOT.get(); }
    public static boolean disableBackportPearlTickets() { return SPEC.isLoaded() && PEARL_TICKETS.get(); }
    public static boolean akashicBookIsolation() { return SPEC.isLoaded() && AKASHIC_COPY.get(); }
    public static boolean inventoryBookFix() { return SPEC.isLoaded() && INVENTORY_BOOK.get(); }
    public static boolean charmRecipe() { return SPEC.isLoaded() && CHARM_RECIPE.get(); }
    public static boolean charmRepair() { return SPEC.isLoaded() && CHARM_REPAIR.get(); }
    public static boolean evilcraftCapture() { return SPEC.isLoaded() && EVILCRAFT.get(); }
    public static boolean reliquaryCapture() { return SPEC.isLoaded() && RELIQUARY.get(); }
    public static boolean goetySoulAbsorber() { return SPEC.isLoaded() && GOETY.get(); }
    public static boolean storageSafety() { return SPEC.isLoaded() && STORAGE.get(); }
    public static boolean flaskProtection() { return SPEC.isLoaded() && FLASK.get(); }
    public static boolean qshopCodec() { return SPEC.isLoaded() && QSHOP.get(); }
}
