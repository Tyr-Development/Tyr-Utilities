# Conditional inventory retention

Utilities [#54](https://github.com/Tyr-Development/Tyr-Utilities/issues/54) · Minecraft 1.21.1 · NeoForge 21.1.265

Set `conditionalKeep = true` in `config/tyr-utilities-compatibility.toml` and restart for testing.
The standalone default is off. Leave the installed pack and its providers intact until
the replacement passes gameplay QA. If Smart Keep Inventory is installed, it owns
the feature and the independent [#75](https://github.com/Tyr-Development/Tyr-Utilities/issues/75)
XP repair still applies. Utilities also declines activation if Corail Tombstone or Curios
is installed outside the supported versions below.

## Data and behavior

Use `data/<namespace>/smart_keep_inventory/condition/<name>.json` in a server datapack.
The highest-priority file for an ID wins. The optional `player` and `killer` fields use native
entity predicates. The optional `damage` field uses the native damage-source predicate.
All supplied predicates in a rule must pass. The killer is the damage owner, falling back
to the victim's native kill credit only when the owner is absent. A missing killer cannot
satisfy a killer predicate. Set `disabled` to true to turn a rule off. Supply at least one
predicate for each active rule. A malformed rule fails reload before replacing the rules.

Any matching rule retains inventory. The player also retains XP if any matching rule
allows it (`keepExperience` defaults to true). A true vanilla keepInventory rule still wins.
Ordinary deaths keep the normal drop and XP paths. The decision belongs to the victim
through respawn, including quit and rejoin while dead. A predicate change during that
interval takes effect on the next death. No item stacks, XP balances or cooldowns are
stored by this feature.

The current [TMM inputs](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/tree/597555c07906801a2f1d3e42266d80efc0ec8d3b/kubejs/data)
already supply a Newbie player predicate with XP and disable the boss rule.
Progression remains the sole owner of the tag. Utilities supplies no default boss grant.

## Compatibility evidence

- Smart Keep Inventory 1.21.1-1.0.1-neoforge defines the condition directory, predicates
  and `smart_keep_inventory:deathData` list of inventory and experience context IDs.
  The native replacement reads and writes that list for matched, pending respawns.
- Corail Tombstone 9.5.6 records XP at the death event before drops and can pay a PvP
  killer immediately. For protected XP, leave both actions to vanilla by skipping that
  accounting. Its grave and soulbound handlers consult separate inventory checks.
- Curios 9.6.1+1.21.1 uses the death rule as a default. Its explicit config and individual
  item overrides still win. Other mods with independent container storage or drop rules
  may require their own compatibility tests.
- Native Player drops and ServerPlayer restore consult keepInventory independently.
  Only their victim-specific reads change. Inventory-only restoration uses the same
  inventory transfer as vanilla before the player clone event and leaves XP alone.

## Pending gameplay checks

Use a disposable server and matched clients. Compare the unchanged installed setup to
the replacement in a separately approved test profile. Record the exact mod list and rule
settings. Hold off on a pack switch until the following cases pass.

1. Give a Newbie and a graduated player different XP levels with partial bars, named
   items, equipped Curios, a filled backpack and soulbound gear. Test ordinary, boss,
   environmental and PvP deaths on both. Compare health, ghost state, effects, graves,
   ground drops, retained inventory, XP, killer awards and item counts after respawn.
2. Repeat across dimensions and simultaneous deaths. Disconnect while dead, restart
   and respawn. Compare a pending death saved by Smart Keep and a new one. Check
   normal dimension travel, canceled death and an unrelated player's rule.
3. Test inventory-only and overlapping rules, a killer rule with and without a killer,
   a damage predicate, disabled boss override, reload and graduation. Repeat with
   keepInventory true, each optional provider absent, Smart Keep present and the
   feature off. Preserve explicit Curios overrides and normal XP loss where applicable.
