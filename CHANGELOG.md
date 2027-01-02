# Changelog

## [Unreleased]

- Let scouts verify a safe adjacent approach when the original observation spot is blocked. Use the companion's safe departure position when no rendezvous near the owner is available.
- Add per-client Soul pulse intensity, heartbeat volume, reduced motion, critical warnings and recovery display controls. Use recovery cycle IDs and damage tick ordering to reject repeated one-shot effects.
- Preserve server Darkness independently of the client's Soul settings. Add coverage for disabled Darkness and stronger external effects.
- Add a persistent read-only scout expedition. A companion walks to a previously observed source inside its worksite, verifies line of sight, returns, and records the result in its journal.
- Declare expedition translation keys explicitly so CI validates every message in both languages.
- Add owner-defined worksites and a read-only permission preview. Enforce home protection, worksite radius, allowed dimensions, spawn protection, block deny rules, and explicit claim and natural-origin verification before any future gatherer can request permission.
- Record the passing home persistence and hazard rejection GameTest.
- Add a persistent companion home and owner-only recall to its loaded, safe landing position within the same dimension.
- Record the passing inventory transfer, expansion, full-inventory remainder and player save round-trip GameTest.
- Record the passing visible-resource survey, melee reach and owner-death regressions.
- Enforce melee reach, line of sight and owner range for companion attacks. Stay suppresses pursuit while permitting nearby self-defense.
- Add a read-only `/eternalfriends survey` command. Record up to eight visible source sightings per learned sample, including dimensions, biomes, positions and observed Y ranges.
- Record the clean build and passing sample ownership and persistence checks from GitHub Actions.
- Add the owner-only companion pack with 27 slots and a permanent expansion to 54 at level 50. Save both inventories in the owner's player record and restrict the menu to shift-click transfers.
- Record the green integration rerun for covenant ownership, dimension collisions, ordinary discard and Soul recovery snapshots.
- Add `/eternalfriends learn` and `/eternalfriends journal`. A companion learns a supported sample held by its owner without consuming items or awarding XP. Lesson records survive save and reload.
- Restore the second owner's seal after the name tag and lead test so the credential rotation assertion starts with its intended inventory state.
- Protect the canonical companion and its equipment from ordinary destructive entity removal. Keep the normal Minecraft chunk save and unload path.
- Show the server's recovery timer and pause state in the Soul HUD. Unloaded companions report unavailable status, and status updates play no pulse, sound or Darkness.
- Record passing `/kill` and orphan death regressions from GitHub Actions.
- Persist the spawn dimension for new covenant bonds. Reject ambiguous loaded UUIDs across dimensions, including wrong-owner or wrong-type entities with the same UUID. Continue reading legacy reservations without a dimension.
- Record the passing ledger-loss and restore regression in CI.
- Enforce companion ownership before vanilla entity interactions can rename or leash it. Extend the stolen-covenant GameTest through the normal interaction entry point.
- Record the passing portal and teleport rejection regression in CI.
- Keep unauthorized companions and ambiguous bonds out of vanilla death and equipment drops. Handle direct zero-health transitions through the same collapse gate as damage.
- Verify the vanilla `/kill` command against the canonical companion and exercise direct death calls on an unauthorized orphan in GameTests.
- Record the successful clean build and eight GameTests covering safe wake, the updated combat guards and Soul Collapse after generic damage.
- Mark worlds before publishing the first covenant reservation and when loading existing bonds. A missing ledger in a marked world blocks replacement credentials and companion summons until the original ledger is restored.
- Block vanilla cross-dimension portals and teleports for companions. Minecraft 1.21.1 can remove the source before confirming the destination accepted it. Same-dimension seal recall is available.
- Keep gravity and block collision active for unmounted companions when goals are paused. Downed companions can land and complete recovery after reaching safe ground.
- Coalesce Soul damage pulses for the current owner session across dimensions. Clear stale overlays on login, logout and respawn, and discard damage from previous or offline sessions.
- Add a GameTest for the 100-tick Collapse Darkness effect, owner health, and repeated hits or NBT reload during the same cycle.
- Reject damage from a player or companion projectile even when the damage source omits the attacker. Exclude owned hostile mobs from companion targeting and melee.
- Record the passing JAR content and checksum audit in the checklist and test report.
- Pause the last recovery tick on hazardous ground. Allow the owner to recall the same downed companion within the dimension so it can wake after landing safely.
- Send Soul Resonance pulses only on connections that support the mod's payload channel.
- Verify every packaged class and resource against the clean Gradle outputs before hashing or uploading the alpha JAR. Keep a separate packaging log in CI.
- Grant companion melee XP only after Minecraft confirms the kill. A canceled death grants no XP, and completed kills still use the saved combat cooldown.
- Verify canceled deaths, confirmed melee kills, and the combat cooldown in a NeoForge GameTest. Record the passing build and checksum in `TEST_REPORT.md`.
- Hold a companion at a fixed height below the world while a safe void rescue is unavailable. Keep its existing identity and pause downed recovery until it lands.
- Record the verified CI cache restore and the passing GameTest for waiting in the void with an unavailable owner.
- Require a changelog entry for every repository change before committing. Record the change and its impact in this file.

## 0.1.0-alpha development history

The verification notes below describe the state at each change. See [TEST_REPORT.md](TEST_REPORT.md) for the latest results.

### Initial source snapshot

- Integrated initial implementation into user's official NeoForge template.
- Pure Java progression, recovery, one-to-one owner ledger and credential rotation, with seven standalone test suites.
- Added candidate server entity, letter/seal, follow/stay, recall, melee, XP, early auras, Soul Collapse and client pulse renderer.
- Added EN/ID strings, original procedural skins, animated letter, seal and nine audio effects.
- Added reproducible asset scripts, static checks, logs, build and manual test instructions.
- Build blocked at Gradle distribution DNS; no JAR or runtime test. See TEST_REPORT and KNOWN_ISSUES.

### Repository bootstrap (same alpha version)
- Separate standalone core test sources from Gradle's standard test discovery; retain coreTest as a mandatory dependency of check.
- Add CI clean build, asset verification, logs, distribution inspection and SHA-256 artifact. CI execution pending.
- Add AGENTS.md repository guidance, repeat pure Java and asset validation, preserve original and recheck logs.

### P0 build and CI repair

- Isolate the standalone suite in `coreChecks` for the GitHub baseline, where Gradle's standard `test` task attempted to discover it. Keep `coreTest` required by `check` and preserve standard test discovery.
- Match the Gradle 9.2.1 bootstrap JAR to the pinned distribution and check the downloaded distribution against the upstream SHA-256. CI checks localization and rejects obvious development entries before packaging an alpha artifact.
- Audit GitHub Build #1 and compile the source with the cached target APIs. The sandbox blocks the Gradle clean build before configuration.

### P0 covenant ownership and persistence

- Preserve existing UUIDs and covenant NBT fields, and write a versioned reservation before adding the companion to the world. Release the reservation after a confirmed spawn rejection. Use atomic file replacement for credential and reservation writes.
- Preserve unreadable, malformed, or unsupported saves for repair and deny covenant operations on them. Treat missing or ambiguous loaded companions as unavailable. A full inventory leaves existing credentials in place. The recovery command limits rotations to one per second per player and item.
- Add JUnit coverage and three NeoForge GameTests for owner isolation, spawn rejection and retries, NBT round trips, failed writes, canceled and fatal damage, and restoration of a downed companion. Wire the development tests into CI before artifact upload and exclude the fixtures from the mod JAR.
- Remove deprecated FML event-bus annotations and use the target's chunk-coordinate availability API. See `TEST_REPORT.md` for development server results and pending distribution checks.

### P0 combat safety
- Reject attacks when owner is offline, dead or in another dimension; clear invalid combat targets before vanilla AI tick. Pending compilation and runtime validation.

### Skin revision
- Reworked 12 existing skin textures with individual palettes, fringe patterns, garment motifs and outer-layer ornaments. Added deterministic generator; original identity IDs retained.

### GeckoLib prototype
- Added candidate dependency, GeoEntity controller and client renderer, 12 procedural model/texture pairs and idle/walk/downed animation assets. Preserves skin indices and gameplay data. Uncompiled prototype.

### P0 GeckoLib safety patch
- Pause AI before vanilla tick for unauthorized, offline, dead or cross-dimension owner; clear target/navigation. Pause downed recovery until owner is alive and in same dimension. This is a deliberate conservative gameplay policy pending runtime verification.
- Add explicit GeckoLib geometry CI validation and failure log collection.
- Add local upstream skill reference notes and repository reading policy (not full skill mirror).

### P0 placement safety

- Validate the companion's actual bounding box and require safe, loaded landing space for summoning, recalling, and same-dimension void rescue. Reset movement and fall distance on arrival.
- Run build and regression checks in GitHub Actions. Read the relevant Minecraft Codex skills before editing.
