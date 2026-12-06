# Release readiness — 0.10.0 update candidate

Loadout Studio is already available through the Plugin Hub. This document describes the proposed 0.10.0 update, not approval of that update. See [validation](VALIDATION.md) for existing evidence and the remaining acceptance limits.

## Update scope

The update adds local DPS estimates and an optional measured-DPS overlay, improves imported setups and item lookup, compacts comparison screens, and fixes Notes, draft recovery and Bank-filter coexistence. [Changelog](../CHANGELOG.md).

## API review

- **Menus:** NPC DPS and Bank setup/section entries are local UI controls. Item withdrawals/equipping continue through native item operations; no injected input, automated game action or direct action invocation is introduced.
- **Bank lifecycle:** review restoration of moved native widgets, temporary tags, placeholder allocation, Potion Storage and explicit handover when another filter is active. The plugin does not depend on Inventory Setups or Bank Tag Layouts classes.
- **Session state:** libraries and drafts are character/profile scoped. Delayed callbacks and measured-DPS state must not cross profile, target or session changes.
- **Wiki networking:** only explicit source/search actions may request Wiki content. Persistent caching, request spacing and cooldowns remain in place. Gear and saved setups are not uploaded. [Request policy](wiki-network-policy.md).
- **DPS data:** NPC stats and portraits are bundled. NPC search and calculation do not request Wiki data at runtime. The calculator reports estimates and observed damage; it provides no boss-mechanic prediction or combat automation.
- **Packaging:** standard Java 11 build, existing compile-only RuneLite dependency and no new runtime library. External asset/data notices remain bundled. [Credits](ASSETS.md).
- **Discord:** webhook delivery is excluded. No webhook setting or sender belongs to this release.

## DPS limits

The README lists supported weapons, ammo and set effects. Not all game effects, encounter phases or elemental weaknesses are modelled. Ruby bolts need the selected target's current HP; reset/validation is applied when targets change. Measured DPS uses observed damage and elapsed ticks and can differ from theoretical setup DPS. It does not measure player skill or guarantee kills per hour.

## Submission state

The release is being prepared locally. No new Hub approval, merge or live publication is claimed. No fresh client test is required or claimed by this preparation; the user explicitly chose to prepare the update without that step. Automated CI for the exact uploaded commit will be separate evidence.
