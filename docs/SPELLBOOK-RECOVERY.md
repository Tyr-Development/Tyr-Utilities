# Recovering spellbooks from Corail Tombstone

[Utilities #66](https://github.com/Tyr-Development/Tyr-Utilities/issues/66) covers the placement part of [Progression #231](https://github.com/Tyr-Development/Tyr-Progression/issues/231). The independent casting fix belongs to Progression.

The common `spellbookRecovery` switch defaults on. It requires both Tombstone `9.5.6` and Curios `9.6.1+1.21.1`. Turning off Corail's own Curio auto-equip also bypasses this feature. Only a `curios:spellbook` item sent to the `spellbook` handler is eligible. Iron's provides this tag. Utilities has no dependency on its casting code.

## Evidence

The [pack pins](https://github.com/Tyr-Development/Too-Much-Magic-Modpack/tree/0abdb302748e7910e20c78a0329fac29e263d965/mods) match the SHA-512 digests under `providers/compatibility-lock.json`. Inspection of the two JARs establishes the following behavior.

1. `InventoryHelper.autoequip` builds a list of indices into the inventory being recovered. The public `CompatibilityCurio.autoEquip` resolves a handler from each item's tags. The private overload receives just the handler and item. Neither supplies the original Curio index. A grave inventory index cannot be used as an equipment index.
2. The private overload iterates from the highest index down. With two empty slots, the first active and the second inactive, an otherwise valid book can pass the emptiness and `isItemValid` checks at index 1. Corail calls `setStackInSlot` with a copy and returns success. Its caller clears the corresponding grave entry on success only.
3. Curios' `DynamicStackHandler.isItemValid` checks item and slot compatibility, native equip permission and the `CurioCanEquipEvent` result. It does not consult the handler's per-index active states. `CurioInventoryCapability.findCurio(String,int)` excludes explicitly inactive slots. A recovered book can therefore be present but unavailable to ordinary equip lookups even when a usable empty slot exists.

Descending order alone does not establish a provider defect. The active-slot mismatch is the reason for the intervention. The original player's slot states were never captured. This evidence cannot identify the cause of a failure when all slots were active.

## Placement and fallback

The guarded helper tries the first active, empty slot that accepts one book. It checks the current handler, bounds, active flag and vacancy again after the provider event before writing a single copy. A denied index may be skipped. If none qualifies, Corail receives failure and handles the remaining item normally. There is no sorting, resizing, capacity grant, second grave removal, cosmetic write or move of an existing item. No player or death data is retained between calls.

Review new versions against [Corail's tracker](https://github.com/Corail31/tombstone_lite/issues) and the exact native code. [#139](https://github.com/Corail31/tombstone_lite/issues/139) covers ordering among different slot types. [#343](https://github.com/Corail31/tombstone_lite/issues/343) concerns Accessories. Neither documents this exact inactive Curios slot case. Track upstream reporting in Utilities #66. Retire this workaround if upstream handles the active states. If a later provider supplies the original index, prefer that index only while active, empty and eligible. A version change requires a fresh review.

## Gameplay checks still needed

Use a disposable player and a second control player. Record active flags, stack components, grave contents and actual spell casts before and after each attempt.

- Start with one book in a secondary slot without dying. Compare casting from the same slot after recovery. Compare server and client selection and exact mana debit.
- Recover with one, two and three legal slots. Compare all-active, last inactive, occupied primary, sparse, full, no slots and vetoed equip cases. Verify the book exists exactly once. Keep other items and cosmetic slots unchanged.
- Repeat with both players recovering, Keep Inventory, relog, disabled utility, disabled Corail auto-equip, and either provider missing or outside the reviewed versions. Check ordinary Corail fallback and absence of a duplicate item.
