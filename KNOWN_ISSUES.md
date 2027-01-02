# Known issues / release blockers — 0.1.0-alpha

**Alpha.** The clean build and nine GameTests passed in CI on `300efb6`. Packaged client startup and survival play are still unverified. Current gameplay scope is singleplayer offline. Use a disposable world.

## Scope and explicit gaps against V2.3
- Foundation: right-click or sneak-click selects gender and randomizes skin. The selection GUI, custom names, appearance preview and portal sequence are absent. Physical copies of old credentials may remain after rotation. Repeated recovery of the same item is limited to once per second per player.
- Ledger and recovery: the server writes reservations before spawn and blocks commands and companion authority when ledger contents are malformed, unknown, or cannot be saved. Marked worlds also reject a missing ledger. Preserve `eternalfriends_covenants.dat` and `eternalfriends_covenants.dat.bound` with the world backup. A crash before the entity is saved can still strand the bond. Worlds missing both the ledger and the marker, including older backups, cannot be identified by the marker check. Recovery after external removal needs reconciliation with chunk saves. Measure server-thread write latency and verify power-loss ordering across files.
- Companion: basic follow/stay, owner defense and melee, same-dimension recall only. No advanced pathfinding, doors, idle repertoire, dimension travel, chunk tickets, permanent recovery of removed entities. Void rescue only when owner is online in same dimension with suitable landing position; explicit removal can strand the bond. Missing entity intentionally does not auto-respawn to avoid duplicates. Downed visual is a simple rotated renderer, not custom hitbox or animation; environmental physics and death event compatibility untested. Direct die override may bypass other mods' death hooks. Mod compatibility and safe landing checks are not complete.
- Progression: 1–200 domain formulas and thresholds implemented and tested. Combat XP requires Minecraft's kill callback for the current melee target and has a saved 100-tick cooldown. Broader mod compatibility and anti-farm behavior remain open. Five early vanilla buffs are implemented; other milestone abilities, configurable stat curves, mana usage, magic, rank effects, profession, advancements, and ability toggles/cooldowns remain pending.
- Expedition: deliberately not implemented; no world mutation, block breaking, harvesting, item delivery, tool durability, resource journal, claim hook, inventory GUI, queue or simulated drops. Fail-closed until protection/inventory integration can be tested. No fake resources or XP for pretend work.
- Personality, memory, narrative chapters, full GUI, full HUD, custom animation, music, voice, ambient loops, elemental visual progression not implemented. Basic localized dialogue only.
- Soul: owner-targeted pulses coalesce valid HP loss for the current owner session. The client clears its overlay on login, logout and respawn. Packet timing, rendering and effect priority remain unverified in a live client. Persistent event IDs, recovery HUD, remote snapshots, periodic audio and accessibility controls are still pending.
- Audio: 9 procedural OGG files verified on disk only. No listening test or Minecraft playback; not voice acting or soundtrack. Some events use owner notification rather than world positional playback. Missing full V2.3 audio groups/loop and spatial requirements.
- The standalone and JUnit suites cover domain logic. Development GameTests exercise real NBT, ownership, recovery and the dedicated-side code path with fake server players. Two connected clients, LAN, interrupted process termination, runtime packet isolation, claims and performance remain untested. Use the [P0 runtime matrix](docs/P0_RUNTIME_TEST_PLAN.md) for follow-up.

## Decisions
Use the pinned toolchain and the official Gradle 9.2.1 wrapper JAR. The next runtime gate requires the verified alpha JAR on both client and dedicated server. Use isolated Minecraft worlds to run the runtime and gameplay matrix.

- The combat safety patch compiles. Specific AI transitions after owner death, relog, or dimension changes still require validation. Friendly fire defenses depend on attacker or projectile ownership attribution available to NeoForge. Arbitrary modded damage and indirect fire without attribution remain unverified.

- Revised skins remain procedural classic-model textures; actual in-game rendering, slim models, emissive layers and advanced animations are not validated or implemented by this revision.

## GeckoLib prototype blockers
GeckoLib 4.7.5 is required. Client checks remain for equipment rendering, animation transitions, nameplates, head tracking, and downed pose. Twelve textures use six geometry layouts.

- The landing check covers nearby hazards recognized by Minecraft pathfinding. A GameTest verified that an existing downed companion waits in the void with recovery paused while its owner is unavailable. Finding a landing in a live client, cross-dimension recall, and recovery of a missing companion remain open.
- GitHub Actions verified landing on magma without waking, then safe recall and wake with the same companion. Modded surfaces and client downed physics remain unverified.
- Cross-dimension companion travel is disabled pending a recoverable transfer. Vanilla portal and teleport paths can remove the source before the destination accepts it. Companion inventory should stay in the source dimension until there is a validated transfer path.
- Unauthorized companions remain quarantined when damage, a direct death call or zero HP would otherwise trigger equipment drops. The GameTests for these paths are pending. External deletion and compatibility with mods that intercept death still require validation.
- Normal entity interactions now check the loaded bond before vanilla item behavior. Packet behavior with two connected clients and interactions introduced by other mods still need validation.
