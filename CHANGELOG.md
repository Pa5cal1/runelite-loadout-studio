# Changelog

## 0.10.0 — update candidate

- Add a local DPS calculator using worn equipment or a saved setup, NPC search, potions, hearts, prayers and pre-pot preferences. Show Builder estimates and compact setup comparisons. Supported special weapon/ammo effects are described in the README; estimates do not model every game mechanic.
- Add an optional Actual DPS overlay with configurable compact display and statistics. It uses observed damage; target/profile changes clear measurement state. Estimates and measurements can differ.
- Improve Inventory Setups and Bank Tag conversion, preserve supported item variants and container positions, and let players select individual setups from a shared bundle. Group skipped imports and show their names and reasons.
- Improve Bank menu sections, missing-item layout handling, Potion Storage observations and handover to other Bank filters. Item operations remain native; no automatic withdrawal or equipping is added.
- Fix Notes typing/caret/autosave and strengthen character/profile draft recovery. Expand local item lookup and Wiki equipment parsing, including two-handed weapons and supply quantities requiring review.
- Refresh sidebar screenshots and interaction previews, and retain asset/data attribution. The NPC dataset is bundled separately under its stated licence; no new runtime dependency is added.

Discord webhook delivery is not part of this update. Bank Tag codes can still be copied and shared manually.

## 0.9.1-rc.18 — previous Plugin Hub release

Character-specific loadout library, Wiki presets, owned alternatives, import/export and native Bank layouts. The final candidate included Library section drops and autosave fixes.
