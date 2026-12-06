# Asset credits

The bundled `github.png` mark matches the support button in [Quest Helper](https://github.com/Zoinkwiz/quest-helper/blob/b9b93706618a7b7fe7e5ea30e9a9ef35ba09673e/src/main/resources/github.png).
Quest Helper's BSD-2-Clause notice ships as `quest-helper-LICENSE.txt`. The mark identifies the destination on GitHub.

`docs/screenshots/gear-differences-tooltip.png` is an offline render of an actual item tooltip with example stock observations. It contains no player-specific data.

`AutomaticItemExclusions.java` contains exclusion data adapted from Inventory Setups' search filter at revision `16f2c0a319672c2e19738276a17de63aea7216fa`. The existing bundled Inventory Setups BSD-2 notice applies; this is local source data, not a runtime dependency or download. The ID compatibility fixture records the declared constants from RuneLite API 1.13.3 and the inspected custom variation table for offline tests.

The root `icon.png` is a 32 by 32 pixel nearest-neighbour render of the bundled OSRS Combat Tutor icon, prepared for the Plugin Hub listing. The same Jagex attribution below applies.

The bundled `src/main/resources/com/loadoutstudio/combat-tutor.png` is the OSRS Combat Tutor map icon. Source: [Combat Tutor icon on OSRS Wiki](https://oldschool.runescape.wiki/w/File:Combat_Tutor_icon.png), image URL https://oldschool.runescape.wiki/images/Combat_Tutor_icon.png. RuneScape artwork is copyright Jagex. The project license does not transfer ownership of Jagex artwork. Review artwork permissions before public distribution. The current sidebar and header use Combat Tutor.

The small PNG is bundled in the plugin and scaled with nearest-neighbor rendering. Runtime code does not fetch it or other Wiki images. Other sidebar controls are locally drawn; item sprites use RuneLite ItemManager.

## DPS target portraits

The PNGs in `src/main/resources/com/loadoutstudio/dps-targets` depict Old School RuneScape NPCs. The original game artwork is © Jagex Ltd. The PNGs come from the [OSRS Wiki calculator's monster artwork](https://github.com/weirdgloop/osrs-dps-calc/tree/74958b18f6559cf1bf58f7ac74e7a442a7ac8e2f/cdn/monsters), with the filenames normalized for local lookup. The bundled portraits fit within 112 × 58 pixels and keep their original aspect ratio. See the [Jagex Fan Content Policy](https://legal.jagex.com/docs/policies/fan-content-policy). The plugin reads these packaged resources locally.

## Inventory Setups compatibility mapping

SetupVariationMapping adapts the extra item-group table from [InventorySetupsVariationMapping](https://github.com/dillydill123/inventory-setups/blob/master/src/main/java/inventorysetups/InventorySetupsVariationMapping.java), retrieved 2026-10-23. Copyright (c) 2019, dillydill123; BSD 2-Clause. The full license is included in src/main/resources/com/loadoutstudio/inventory-setups-LICENSE.txt and packaged in the JAR. The plugin does not download or execute source code at runtime.

## Bolt Pouch mapping

GearContainers bundles the bolt-type-to-Item-ID mapping from Inventory Setups Bolts.java (retrieved 2026-10-23, BSD-2-Clause). Its full notice is retained in the source and the existing packaged inventory-setups-LICENSE.txt. This is bundled compatibility data, not a runtime dependency or download. Combat attack-option labels are read from the local game-cache DBTable; no Inventory Setups classes are loaded.

## Documentation screenshots

The sidebar PNGs and DPS interaction GIF in docs/screenshots are offline renders of actual Loadout Studio Swing components with explicit example data. The 6 December refresh uses the development JAR and local example item stats/sprites; it is not a native-client capture. The diagnostics view uses example counters and the same actual sidebar support controls. Three additional settings previews are generated from the current config declarations and default values; they reconstruct the documentation view rather than capturing the native ConfigPanel. They are labeled UI previews, not live game screenshots. They contain no player-specific state.

Item artwork is copyright Jagex. The small sprite inputs were obtained once for documentation preparation from RuneLite's static item-icon service, for example https://static.runelite.net/cache/item/icon/12931.png. They were reused locally to render the previews. Individual input sprites and the local renderer are not bundled into the plugin. Runtime sprites continue to use RuneLite ItemManager; these screenshots add no Wiki or image requests to the plugin. The project license does not transfer ownership of RuneScape artwork.

Settings previews use RuneLite fonts, styling and the section-arrow resource from the RuneLite client. See the [RuneLite source and license](https://github.com/runelite/runelite). No additional runtime image request is introduced.

The 0.9 sidebar wordmark treatment, route glyphs and checkbox controls are locally drawn Java UI code. They introduce no downloaded fonts or image requests. Settings documentation continues to represent the native RuneLite configuration style.

`src/main/resources/com/loadoutstudio/combat-achievements.png` is the previous OSRS Combat Achievements Character Summary icon, retained as a legacy asset. Source: [OSRS Wiki asset page](https://oldschool.runescape.wiki/w/File:Combat_achievements_icon.png), image URL https://oldschool.runescape.wiki/images/Combat_achievements_icon.png. Artwork copyright Jagex. Bundled locally; no runtime image requests.


Potion-storage enumeration and native operation routing follow RuneLite PotionStorage.java and LayoutManager.java (Adam, 2024; BSD-2-Clause). The notice is bundled as src/main/resources/com/loadoutstudio/runelite-potion-storage-LICENSE.txt. This local adapter does not require Bank Tags to be enabled and introduces no external requests.

## DPS NPC statistics

`src/main/resources/com/loadoutstudio/dps-npcs.tsv` holds combat statistics for every attackable NPC version from the [OSRS Wiki](https://oldschool.runescape.wiki) infobox_monster data (OSRS Wiki contributors, CC BY-NC-SA 3.0). The data file is distributed under that licence, separately from the BSD-2-Clause plugin code; `dps-npcs-SOURCE.txt` next to it lists the source and the changes made. It is generated offline with `scripts/generate-dps-npcs.py` and bundled in the JAR, so the DPS calculator makes no runtime Wiki request for NPC statistics. Game statistics are owned by Jagex.

## Bundled automatic item preferences

`automatic-item-exclusions.txt` and `nonstandard-default-items.txt` contain the same preference sets formerly written as Java constants in AutomaticItemExclusions. The IDs were resolved with RuneLite API 1.13.9 and checked against the previous compiled sets for every 16-bit item ID. They retain the existing Inventory Setups BSD-2 attribution above. These packaged data files are read locally; no download or runtime code loading is involved.
