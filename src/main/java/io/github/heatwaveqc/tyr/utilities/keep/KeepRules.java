package io.github.heatwaveqc.tyr.utilities.keep;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.advancements.critereon.DamageSourcePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/** Server datapack rules. Vanilla evaluates the actual victim, responsible killer and source. */
@EventBusSubscriber(modid = "tmm_safe_spawn")
public final class KeepRules {
    private KeepRules() {}

    private static volatile List<Rule> rules = List.of();

    record Rule(Optional<EntityPredicate> player, Optional<EntityPredicate> killer,
                Optional<DamageSourcePredicate> damage, boolean keepExperience, boolean disabled) {
        private static final Set<String> KEYS = Set.of("player", "killer", "damage", "keepExperience", "disabled");
        static final Codec<Rule> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.CODEC.optionalFieldOf("player").forGetter(Rule::player),
                EntityPredicate.CODEC.optionalFieldOf("killer").forGetter(Rule::killer),
                DamageSourcePredicate.CODEC.optionalFieldOf("damage").forGetter(Rule::damage),
                Codec.BOOL.optionalFieldOf("keepExperience", true).forGetter(Rule::keepExperience),
                Codec.BOOL.optionalFieldOf("disabled", false).forGetter(Rule::disabled)
        ).apply(i, Rule::new));

        static Rule parse(com.mojang.serialization.DynamicOps<JsonElement> ops, JsonElement data) {
            if (!KEYS.containsAll(data.getAsJsonObject().keySet()))
                throw new IllegalArgumentException("Unknown conditional keep field");
            Rule rule = CODEC.parse(ops, data).getOrThrow();
            if (!rule.disabled && rule.player.isEmpty() && rule.killer.isEmpty() && rule.damage.isEmpty())
                throw new IllegalArgumentException("Supply a player, killer or damage predicate");
            return rule;
        }

        boolean matches(ServerPlayer victim, DamageSource source, Entity attacker) {
            return !disabled
                    && (player.isEmpty() || player.get().matches(victim, victim))
                    && (killer.isEmpty() || attacker != null && killer.get().matches(victim, attacker))
                    && (damage.isEmpty() || damage.get().matches(victim, source));
        }
    }

    static boolean supported(boolean smartKeep, String tombstone, String curios) {
        return !smartKeep && (tombstone == null || tombstone.equals("9.5.6"))
                && (curios == null || curios.equals("9.6.1+1.21.1"));
    }

    private static String version(String id) {
        return ModList.get().getModContainerById(id).map(m -> m.getModInfo().getVersion().toString()).orElse(null);
    }

    public static boolean enabled() {
        return CompatibilityConfig.conditionalKeep() && supported(ModList.get().isLoaded("smart_keep_inventory"),
                version("tombstone"), version("curios"));
    }

    @SubscribeEvent
    public static void reload(AddReloadListenerEvent event) {
        if (!enabled()) {
            rules = List.of();
            return;
        }
        var ops = event.getRegistryAccess().createSerializationContext(JsonOps.INSTANCE);
        event.addListener(new SimpleJsonResourceReloadListener(new Gson(), "smart_keep_inventory/condition") {
            @Override protected void apply(Map<ResourceLocation, JsonElement> files,
                                           ResourceManager resources, ProfilerFiller profiler) {
                List<Rule> next = new ArrayList<>();
                files.forEach((id, data) -> {
                    try {
                        var rule = Rule.parse(ops, data);
                        if (!rule.disabled()) next.add(rule);
                    } catch (IllegalArgumentException | IllegalStateException ex) {
                        throw new IllegalArgumentException("Invalid conditional keep predicate " + id, ex);
                    }
                });
                rules = List.copyOf(next);
                LogUtils.getLogger().info("Loaded {} conditional keep predicates", rules.size());
            }
        });
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        rules = List.of();
    }

    public static DeathRetention decide(ServerPlayer player, DamageSource source) {
        if (rules.isEmpty() || !enabled() || player.isSpectator()) return DeathRetention.NONE;
        var killer = source.getEntity() != null ? source.getEntity() : player.getKillCredit();
        var result = DeathRetention.NONE;
        for (var rule : rules) {
            if (!rule.matches(player, source, killer)) continue;
            if (rule.keepExperience() || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY))
                return DeathRetention.ITEMS_AND_XP;
            result = DeathRetention.ITEMS;
        }
        return result;
    }
}
