# Known issues / release blockers — 0.1.0-alpha

**Alpha.** The clean build and five GameTests passed in CI on `bbac6d9`. Packaged client startup and survival play are still unverified. Current gameplay scope is singleplayer offline. Use a disposable world.

## Scope and explicit gaps against V2.3
- Foundation: right-click or sneak-click selects gender and randomizes skin. The selection GUI, custom names, appearance preview and portal sequence are absent. Physical copies of old credentials may remain after rotation. Repeated recovery of the same item is limited to once per second per player.
- Ledger and recovery: the server writes reservations before spawn and blocks commands and companion authority when ledger contents are malformed, unknown, or cannot be saved. Preserve the original file and restore a consistent world backup if repair is needed. A crash after reservation but before the entity is saved can still strand the bond. The same applies to missing legacy ledger files, external entity removal, or partial backup restores. Recovery of a missing entity needs reconciliation with chunk saves. Identity writes require atomic file replacement and run on the server thread. Measure disk latency with representative ledger sizes. Power-loss ordering across the player, entity, and ledger files remains unverified.
- Companion: basic follow/stay, owner defense and melee, same-dimension recall only. No advanced pathfinding, doors, idle repertoire, dimension travel, chunk tickets, permanent recovery of removed entities. Void rescue only when owner is online in same dimension with suitable landing position; explicit removal can strand the bond. Missing entity intentionally does not auto-respawn to avoid duplicates. Downed visual is a simple rotated renderer, not custom hitbox or animation; environmental physics and death event compatibility untested. Direct die override may bypass other mods' death hooks. Mod compatibility and safe landing checks are not complete.
- Progression: 1–200 domain formulas and thresholds implemented and tested. Runtime XP only on successful lethal melee against a Monster with 100 tick cooldown; cannot prove final death under every other mod. Five early vanilla buffs implemented in source; other 15 milestone abilities, configurable stat curve, actual mana usage, magic, rank effects, profession, advancements, ability toggles/cooldowns and anti-farm policies not implemented. Aura effects may interact with vanilla buffs; not validated.
- Expedition: deliberately not implemented; no world mutation, block breaking, harvesting, item delivery, tool durability, resource journal, claim hook, inventory GUI, queue or simulated drops. Fail-closed until protection/inventory integration can be tested. No fake resources or XP for pretend work.
- Personality, memory, narrative chapters, full GUI, full HUD, custom animation, music, voice, ambient loops, elemental visual progression not implemented. Basic localized dialogue only.
- Soul: source has owner-targeted packet, cooldown for combined damage, threshold messaging, 100 tick Darkness and recovery state. No persistent network event IDs, no full recovery HUD or remote snapshot, no periodic distress/recovery audio, no reduced-motion GUI, no per-client intensity controls. Pulse reset/relog and effect priority not proven. No direct shared HP damage is coded, but runtime testing remains required.
- Audio: 9 procedural OGG files verified on disk only. No listening test or Minecraft playback; not voice acting or soundtrack. Some events use owner notification rather than world positional playback. Missing full V2.3 audio groups/loop and spatial requirements.
- The standalone and JUnit suites cover domain logic. Development GameTests exercise real NBT, ownership, recovery and the dedicated-side code path with fake server players. Two connected clients, LAN, interrupted process termination, runtime packet isolation, claims and performance remain untested. Use the [P0 runtime matrix](docs/P0_RUNTIME_TEST_PLAN.md) for follow-up.

## Decisions
Use the pinned toolchain and the official Gradle 9.2.1 wrapper JAR. The next runtime gate requires the verified alpha JAR on both client and dedicated server. Use isolated Minecraft worlds to run the runtime and gameplay matrix.

- The combat safety patch compiles. Specific AI transitions after owner death, relog, or dimension changes still require validation.

- Revised skins remain procedural classic-model textures; actual in-game rendering, slim models, emissive layers and advanced animations are not validated or implemented by this revision.

## GeckoLib prototype blockers
GeckoLib 4.7.5 is required. Client checks remain for equipment rendering, animation transitions, nameplates, head tracking, and downed pose. Twelve textures use six geometry layouts.

- The landing check covers nearby hazards recognized by Minecraft pathfinding. A GameTest verified that an existing downed companion waits in the void with recovery paused while its owner is unavailable. Finding a landing in a live client, cross-dimension recall, and recovery of a missing companion remain open.
