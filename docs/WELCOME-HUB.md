# Overworld welcome hall

Utilities #36. Optional starter hall for fresh survival worlds. Requires Ars Nouveau 5.14.0
with warp portals enabled. No full pack or runtime acceptance is implied by module CI.

The server reads `config/tyr-welcome-hub.json` at startup. No file or disabled profile means off.
Use the coordinated TMM profile for its materials and cave list. A minimal standalone example follows.

```json
{
  "enabled": true,
  "shell": "minecraft:terracotta",
  "icing": "minecraft:white_concrete",
  "trim": "minecraft:pink_concrete",
  "interior": "minecraft:quartz_block",
  "caves": ["minecraft:deep_dark","minecraft:lush_caves","minecraft:dripstone_caves"],
  "maxRadius": 12,
  "rings": 64,
  "strideChunks": 4,
  "maxChunks": 160,
  "probesPerTick": 64,
  "microsPerTick": 1500
}
```

Keep the older exclusion search disabled when adopting this profile. Native spawn picks the vicinity.
Only the initial spawn event arms creation. An existing save with no checkpoint is never migrated.
The template scans the entire loaded footprint, leaves a five-block gap above terrain and checks
headroom and the border. The floor centers on the native spawn or a nearby loaded site. If no
site fits or a palette block is absent, inspect the log. Creation leaves the ordinary start in place.
Prefab's player-driven house catalog has no pre-login dynamic roster placement contract.

A 17×17 base has a 5×5 foyer, two galleries for 56 vanilla choices, and three narrower galleries
for 60 modded choices, grouped by namespace. A lit ladder runs to the rimmed launch deck.
Step over the rim only with your own fall protection. The hub grants no powers.
The footprint grows only for an oversized roster, up to maxRadius. Over-capacity fails explicitly.
Every door has its own label. The warm-ocean entry intentionally starts offshore, with a separate
dry coastal choice. The nearest verified sample found by the bounded grid is not the global nearest.
Within the sampled chunk, prefer the safe candidate with the longest matching cross in all four
directions, including up and down for caves, up to five blocks. This estimates local interior
distance, not a geometric centroid. Common cave and underground tags supplement the profile.
Right-click a doorway sign to read a long registry ID in full. The roof has a fall warning.

The survey samples vertical noise columns on the server thread, in order of horizontal distance.
An eligible prospect may request one expiring chunk ticket. Only generated interior cells are eligible.
The elapsed limit is cooperative between probes. Generation, one provider call and final block updates
may exceed that target. No fixed performance guarantee. Survey progress, elapsed work and coordinates
are saved per Overworld in `tyr_welcome_hub`. A restart can recheck the in-flight column.
No ticket or player reference is persisted. Biome roster, seed, generator and grid changes hold
routing for review. Keep this profile installed. Disable it only for offline maintenance on a backup.

Ars creates the 1×2 vertical portals. Each binds to its own bottom block, so the ordinary Ars
same-dimension portal check cannot send someone to a stale external coordinate when the adapter
is absent. The optional adapter supplies the checked destination to Ars at actual dispatch.
Players can step back while a cold chunk loads. No mob, projectile, fake, passenger or vehicle travel.
Each ocean landing has one unbreakable platform. Unobstructed routes never silently move.
Operators can use `/tyrhub status` and `/tyrhub retry` to inspect or retry unresolved entries.
Clear an obstructed destination in place for revalidation. Backup before maintenance.

## Acceptance still required

Compare matched cold, underwater, mountainous and cave seeds with the hub off and on.
Record startup, p95/p99/max server ticks, survey counters, chunk requests and generated chunks.
Check first login, two players, normal relog, death with and without a bed, broken beds,
anchor precedence, world border, intentional deck use, Newbie Elytra and RTP. Test ready versus
searching adjacent frames, full-height clearance, changed floor or liquid, cold chunks, shutdown
during search, cave egress and dry versus offshore choices. Check actual biome and coordinates
at arrival. Test explosion, break, dispenser, fluids, piston, harvesting, hostile entry, queued and
projectile dispatch, and an ordinary player-built Ars portal. Reject accidental cross-dimension
travel. No eligibility for public alpha until representative client and server playtests pass.
