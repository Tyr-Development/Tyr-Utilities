# Tyr Utilities

Native mod ID remains `tmm_safe_spawn` for compatibility. Minecraft 1.21.1 / NeoForge 21.1.265 / Java 21. The original Safe Spawn and Infinity Cave controls remain supported. For source verification use Java 21, Gradle 9.2.1, Python 3.11+ (override `-PpythonCommand=...` if needed), curl and `javap` on PATH; run `gradle --no-daemon check jar`. The exact external compile/audit artifacts are hash-verified against `providers/compatibility-lock.json`, never packaged or required at runtime.

## Durability on hover

Set `showDurability = true` in `config/tyr-utilities-client.toml` for a localized remaining / maximum count on tools and armor, even at full durability. The default is off. Existing vanilla durability lines stay in place. If Durability Tooltip (`durabilitytooltip`) is installed, that mod controls the display. This setting is local to each client and independent of Safe Spawn.

## Hold to zoom

Set `enableZoom = true` in `config/tyr-utilities-client.toml`, then bind **Zoom (hold)** under Controls → Gameplay. Hold the key to zoom and scroll to adjust from 2× to 8×. Release to return to normal. The selection starts at 3× and lasts for this client session. The key starts unbound and the feature defaults off. Spyglasses keep their normal behavior. If Just Zoom is installed, it controls zoom instead.

## Provider compatibility lock provenance

The first-pass TMM #1035 candidate lock retains the original source for unchanged rows. Updated rows carry their own `source` (repository, commit and matrix path) and `sourceBlob` identifying the exact surveyed candidate matrix, not an integrated Packwiz metafile. Candidate bytes were hash-verified in [TMM run 47465070833](https://github.com/heatwaveqc/Too-Much-Magic-Modpack/actions/runs/47465070833); the local compile and native ABI checks must still pass, and final TMM selection remains pending. Owner selected Neo Vitae 1.1.55 and Botania Revived 3.0.1 for compatibility investigation; these rows record SHA256 from owner-supplied Drive file metadata and independently advertised publisher hashes. Hosted download must match both, and native dependencies (including Extra Botany), registry/behavior contracts and ABI must be reviewed before release. No claim of resolved dependency holds. TMM #1035 research comment 7430855270 confirms byte-identical Botania ItemBackedInventory, Neo Vitae flask classes and DaemoniumDolorisEntity across these exact versions. Extra Botany 1.0.4 declares Botania >=2.0.2; the native menu shape remains checked. The new Petal Pouch has its own slot-specific acceptance override: preserve it and review the pack-owned embedded-storage tag, insertion/quick-move/hopper paths and item-loss behavior during downstream QA. No blanket setter interception. Foreman decision tests cover ordinary Doloris, true Foreman, unknown versions, and discriminator failures without loading the optional provider. No runtime acceptance implied.

## Optional compatibility configuration

The switches below use `tyr-utilities-compatibility.toml` (common config) and default to false unless specified. Align client and server settings and restart after changes. Check the exact provider versions before enabling a feature. For features transferred from Economy, remove the corresponding legacy hooks during consumer cutover. The mixin gates require the reviewed native loader versions. The source ABI audit checks those versions against the locked JARs.

| Switch | Behavior |
|---|---|
| `psiAssembler` | On for Psi 1.21.1-110, including the portable menu on PsiTweaks 1.21.1-0.10.10-hotfix. Put finished CADs in the socketable slot. Remove any misplaced parts from saved assemblers to restore crafting. |
| `conditionalKeep` | Off by default. Use [per-death retention rules](docs/CONDITIONAL-KEEP.md) when Smart Keep is absent. |
| `smartKeepXp` | On for Corail Tombstone 9.5.6 with Smart Keep Inventory 1.21.1-1.0.1-neoforge. Leave XP restoration to Smart Keep for deaths matching its experience rules. Inventory-only rules leave XP loss and PvP transfers unchanged. |
| `spellbookRecovery` | On by default for Tombstone 9.5.6 with Curios 9.6.1+1.21.1. Recover tagged books in the first eligible active spellbook slot. [Evidence and checks](docs/SPELLBOOK-RECOVERY.md) |
| `akashicBookIsolation` | Akashic Tome 1.8-30. Give the selected manual its own stack so extraction cannot invalidate equipment snapshots. |
| `inventoryBookFix` | Client only. Prevents the transparent Improvable Skills 21.0.2 inventory button from hiding pending tooltip text. Keeps the separately drawn icon and click target. |
| `storageSafety` | Destination-scoped anti-nesting guards; consumer supplies legacy TMM classification tags and Ars Elemental data override if needed. |
| `flaskProtection` | Protects multi-use Neo Vitae flasks from single-bottle Iron's and Occultism consumers. |
| `qshopRegistryCodec` | QShop live server registry access. |
| `goetySoulAbsorber` | Insertion-only native capability. |
| `charmRecipe` | Lossless registered single-effect potion charm crafting and discovery. |
| `charmRepair` | Valid damaged charm exception for ProjectE Repair Talisman. |
| `evilcraftCapture` | Native spirit consumer protection using consumer-supplied `tmm:replication_blacklist`; missing tag fails closed. |
| `reliquaryCapture` | Native Apothic Spawners blacklist/Neo Vitae Foreman discriminator. |

Original donor files and exact provenance remain under `design/migration-inputs/economy-1532aef/`. No pack-specific tag lists, economy implementation or Library dependency are shipped in this port. Release and consumer QA remain separate.

---

### Akashic Tome extraction

Enable `akashicBookIsolation = true` in `config/tyr-utilities-compatibility.toml` on both sides. The standalone default is off. Akashic Tome 1.8-30 shares the selected manual with the previous Tome's contents. The hook copies it after the provider removes the original from the new contents, before the first morph write. Copying earlier would break removal by identity. This keeps the original snapshot encodable when the player drops the selected guide. No packet changes, saved inventory edits or Astral Sorcery dependency.

For [TMM #306](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/306), verify the populated starter Tome with Astral Sorcery 2.0.3.59. Select the Ars Worn Notebook, sneak-drop it, then recover both drops. Expect one standalone manual and the Tome with all 21 other guides intact. Change slots, open another guide, rejoin and check both inventories and the server log. Repeat with a second player observing. Craft the Novice Spell Book using the extracted manual and the iron shovel, pickaxe, axe and sword. Verify one result and no extra manual. Recheck provider behavior before extending the version gate and retire the hook when upstream isolates the selected stack.

### Inventory book verification

[Utilities #45](https://github.com/Tyr-Development/Tyr-Utilities/issues/45) follows the [TMM #507 client test](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/issues/507#issuecomment-7927640222). The lock records the [TMM provider pin](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/blob/c133a649af05fa726f75bc576c268d1e0caeda11/mods/improvable-skills.pw.toml) and SHA-512 of the matching JAR. Only the two client hooks require that exact Improvable Skills version. FTB is an example consumer.

To verify the integrated fix, remove the temporary fix and trace JARs, disable both diagnostic resource packs, set `inventoryBookFix = true` and restart. Hover Night, Rain and Claim Manager in the player inventory without holding Ctrl. Check complete labels, Shift help, ordinary item text, and the book icon and hover. Confirm a locked shortcut stays locked and an unlocked one opens the book. Reopen the inventory to check the new button instance.

## Historical TMM Safe Spawn — #850 / #851

**Standalone source:** imported in [PR #3](https://github.com/heatwaveqc/Tyr-Utilities/pull/3); pack instructions below describe historical donor integration. Run `gradle --no-daemon check jar` with Java 21 / Gradle 9.2.1. No installed cutover or release implied.

First-party initial Overworld spawn selection for the next authorized TMM
test candidate. Minecraft 1.21.1, NeoForge 21.1.265, Java 21, ModDevGradle
2.0.148. Preserves the original seed, world-generation distribution, existing
worlds, personal respawn behavior and native player spawn-radius gamerule.
No new external runtime dependency.

## Behavior and configuration

`SafeSpawnMod` registers a per-world SERVER config and a LOWEST
`LevelEvent.CreateSpawnPosition` listener. Only an uninitialized Overworld
using a noise-based generator is handled. Respect prior event cancellation;
flat/non-noise and debug worlds keep native start rules. Cancellation replaces
the initial spawn at the verified exact X/Z; the native bonus chest configured
feature is attempted if the world requests one.

`tmm-safe-spawn-server.toml` defaults:
```toml
enabled = true
exclusions = ["minecraft:frozen_ocean=1500", "minecraft:deep_frozen_ocean=1500"]
searchRadius = 10000
candidateStep = 256
maxTileProbes = 8000000
maxNoiseSamples = 60000000
maxCachedColumns = 700000
maxTerrainCandidates = 32
optimizedFrozenOceans = true
strict = false
```

Zero disables an exclusion; an empty list disables the search. Invalid,
duplicate or unknown enabled biome IDs cannot be certified. Candidate
selection is distance-ordered, seed-stable, and bounded; a candidate grid
is not an exhaustive enumeration of every possible spawn. The native
horizontal biome locator is a positive-only rejection accelerator, bounded
to 64 calls of at most 2000 blocks; a miss never certifies safety. The
cached dense scan uses a conservative 3x3 quart-column envelope for
each 4x4 tile, accounting for the horizontal corners of vanilla biome zoom.
It scans the two vertical quart layers covering seaLevel-1 only for the
two frozen ocean IDs when the generator/source type, sea level 63 and build
range -64..319 match the tested shape. Other enabled IDs or disabled
optimization use the full height. This is a scoped empirical optimization,
not a proof for arbitrary modded biome resolvers. The scan does not generate
chunks. Base-height and world-border checks screen candidates before the
dense scan; final generated candidate terrain must have dry sturdy ground,
two clear blocks, known allowed actual starting biome, and valid coordinates.

The default fallback for this **test candidate** is non-strict: if no verified
spawn is found, explicitly log `TMM safe spawn NOT CERTIFIED` and let vanilla
select its spawn. Strict mode instead aborts initial spawn. Do not count
either fallback as a passed exclusion check. Strict behavior, default search
budgets and optimized mode still require real-world acceptance.

## Source checks and provenance

Run from this directory with Java 21 and Gradle 9.2.1:
```sh
gradle --no-daemon clean build
```
Build runs the isolated pure-Java checks and native vanilla JUnit climate
control, not a Minecraft server. Test-only native Tectonic control requires
the exact SHA512-verified Tectonic 3.0.28 and Lithostitched 1.8.1 JARs in a
temporary directory, supplied via `-PtectonicAuditDir=/path/to/test-only-mods`.
See the dedicated PR CI workflow for URLs and hashes. Do not bundle these
JARs. The module's original first-party code uses the repository's MIT
licensing contract; no Nature's Compass or upstream code/assets were copied.

Prior evidence: native vanilla and pinned Tectonic registry controls at
2cfe1da56a66ef753ab2922b8b0f6b359efa62a9, run 46175531785, sampled five seeds
(424242, 42, 0, -1, 8675309), 34,820 column observations, 3,328 positive
detections, zero observed two-layer misses at 64-block stride. Actual Tectonic
noise settings were active, not a vanilla fallback. A synthetic clear disk
used 42,805,728 full-height vs 891,786 band samples (48x reduction); timings
are not native performance evidence. The initial-spawn implementation
compiled and 43 pure-Java regression checks passed in CI 46178874157.
Current exact-head checks are recorded on PR #851. Historical development
checkpoints, failures, pins and evidence are retained in #850/#851.

## Integration handoff (next authorized QA candidate)

The designated integration writer must select the module on the **latest**
integration baseline in `manifest/first-party-runtime.json`:
```json
{"directory": "compat/worldgen", "mod_id": "tmm_safe_spawn"}
```
Expected JAR `compat/worldgen/build/libs/tmm_safe_spawn-0.1.0-dev.jar`.
The standard first-party builder/metadata/license/dependency-closure checks
must include this module; no Packwiz external-mod pin or copied upstream
JAR is needed. Record the reviewed immutable source, PR and merge provenance,
reconcile integration source ownership, then include the exact module in the
next authorized test candidate. Do not confuse standalone module compilation
with its presence in the pack. No shared manifest is edited by this feature
branch; no server smoke, package publication or release is authorized here.

## Next-build acceptance (#850)

A — Verify exact candidate provenance, selected JAR/metadata/notice bytes,
new-world server config, `latest.log` selection (seed, exact coordinates,
mode, probes, terrain checks and elapsed time), absence of uncertified
fallback, and copied level.dat seed/spawn. Capture startup time and generated
chunk count. Run dense independent biome-boundary verification, using actual
generated surface biome palettes/height and the native generator, including
positive controls for both target IDs. `MinecraftBiomeBandAudit` is a test-only
callable probe for a loaded disposable world, not a registered command; wire
it through a separately reviewed runtime audit path when needed. The 64-block
sampled controls are not exhaustive distance proof.

B — In an authorized disposable world as OP, `/seed`, then
`/locate biome minecraft:frozen_ocean` and
`/locate biome minecraft:deep_frozen_ocean` give useful approximate discovery
checks from spawn. Record returned positions and actual horizontal distances
from the saved shared world spawn, not the player's scattered position.
A locate miss/approximate distance is not sufficient to certify the disk.

C — Create fresh worlds with the fixed seeds above (and targeted cold-ocean
controls), record loading time, ensure a safe land start and seed preservation,
verify the bonus chest on/off, reload without relocating the existing spawn,
and test spawn scatter/respawn and multiplayer. Check disabled/empty config,
strict/non-strict exhaustion, custom radii, flat/debug and world border with
disposable worlds. Do not apply test config changes to a player's live world.

Report source and actual gameplay acceptance separately. In-world hook
execution, boundary validation, compatibility with the complete pack,
performance, and fallback behavior remain runtime obligations.

## Infinity Cave / Tectonic compatibility (#864)

Restores native Infinity Cave fluid picker only for exact infinity_cave:overworld
noise holder with minY=-128, after Tectonic's constructor injection. Runtime
provider versions must match Infinity Cave 0.7, Tectonic 3.0.28 and Lithostitched
1.8.1; no new required dependency, upstream JAR modification, audit accessor or
terrain router change. Unverified versions skip with a diagnostic. Re-review
when updating pins. Fresh chunks only; no conversion of existing flooded terrain.
C1 audit run 46222062431: 245768 deep air and 1435 lava, all six gates passed.
Production native test checks transformed picker with exact pins, no server boot.
C3 and Tectonic-only matched surface control remain separate QA obligations.
See #837 and #864. Integrate the same tmm_safe_spawn module, not the audit JAR.

### Enchanted candle rituals

With Occultism 1.227.0 and Hexerei 0.5.0.3 installed on both sides, a pack can opt in by supplying an Occultism ritual recipe. Utilities adds no recipe or item of its own. Keep the filename `hexerei-0.5.0.3.jar` because this release identifies itself to the loader as 0.5.

Set `ritual_type` to `tmm_safe_spawn:eternal_candle`. Include exactly one `tmm_safe_spawn:enchanted_candle` ingredient with an `example` holding the display candle’s custom data. The recipe defines its own pentacle, activation, cost and preview. An active potion, growth or sunshine effect and a valid layer are required. Plain and already eternal candles are ineligible.

The native craft ritual handles consumption and delivery. The actual candle supplies every component on the single output. Only the first present glow, herb, swirl or base layer’s melting multiplier changes to zero. Check both world drops and overhead bowl collection, then confirm the candle survives a full burn interval, breaking, placement and a save reload.
