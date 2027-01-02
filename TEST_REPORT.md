# Test report — Eternal Friends AI 0.1.0-alpha

Environment: OpenJDK/Javac 21.0.12.1, Linux container; exact tool versions in `docs/environment.log`. Target Minecraft 1.21.1, NeoForge 21.1.269, Gradle 9.2.1. Test commands and logs are included; no simulated results.

## Executed cases
| ID | Reproduction | Expected | Actual | Status | Evidence |
|---|---|---|---|---|---|
| P01 | scripts/test-core.sh | Levels 1–200 formulas, XP boundaries, rank, milestone count | 2797 assertions pass | PASS | docs/core-test.log |
| P02 | same | Bounds and XP overflow/multi-level | 8 pass | PASS | same |
| P03 | same | Independent cumulative oracle across seeded awards, restore | 108000 pass | PASS | same |
| R01 | same | Single collapse/recovery, pause, restored timer, durations 1–72000 | 224628 pass | PASS | same |
| R02 | same | Sanitize malformed values | 5 pass | PASS | same |
| S01 | same | Finite pulse, exact 50/25/10 thresholds | 14 pass | PASS | same |
| B01 | same | Credentials, cross-owner isolation, one-to-one mapping, token rotation, immutable snapshots | 12 pass | PASS | same |
| A01 | python scripts/verify-assets.py | Parse resources, verify dimensions, models, matching lang keys | 6 JSON/mcmeta, 12 skins, 2 items, 17 keys | PASS | docs/asset-test.log |
| A02 | same | All existing sound refs and actual Vorbis decode valid, non-silent, non-clipping | 9 files pass; 3 pulse and 3 level variants | PASS | same, docs/audio-manifest.json |
| G00 | ./gradlew --no-daemon clean build (twice) | Gradle bootstraps and builds | exit 1, UnknownHostException services.gradle.org before compilation | BLOCKED | docs/build-initial.log, docs/build-final.log |

Total: 335,464 pure-domain assertions in seven suites; two asset validation groups. Does not imply integration or 100% code coverage. No NeoForge classes were compiled in the original container run. `javac --release 21 -Xlint:all -Werror` compiled only core/test classes.

## Mandatory remaining matrix (all NOT TESTED except where marked BLOCKED)
Use a newly created test world and matching JAR checksum. Record exact result and logs separately. The steps describe intended outcomes, not actual observations.

| ID | Steps | Expected | Actual / status |
|---|---|---|---|
| F01 | First login, relog, full inventory, recovery | One usable credential; no loss; old token denied | NOT TESTED |
| F02 | Two players exchange letter/seal; simultaneous use; repeated recall | No unauthorized control or duplicate summon | NOT TESTED |
| F03 | Summon each gender; restart | Same entity UUID, name, skin and stats | NOT TESTED |
| F04 | Recall unloaded companion, void, dimension travel and removal | No duplication; safe restoration | NOT TESTED; cross-dimension/removal restoration incomplete |
| F05 | Kill owner, respawn, logout; restart while downed, unload/reload | Identity, recovery progress remain | NOT TESTED |
| F06 | Normal, canceled, zero, fatal damage; repeated lethal hits; recovery | Only actual loss pulses; one collapse and recovery per cycle | NOT TESTED |
| F07 | Give owner Darkness from other source; set duration 0; offline owner | Preserve stronger effect, obey settings; no replay | NOT TESTED |
| F08 | Test 2 owners, distinct dimensions, LAN and dedicated | No cross-owner effects, no client class linkage on server | NOT TESTED |
| F09 | Levels 10–50 aura near/far, other buffs, downed | Bounded buffs, no unintended stacking | NOT TESTED |
| F10 | All 20 milestone effects and mana/cooldowns | Actual skills work | BLOCKED — 15 milestone abilities and magic not implemented |
| F11 | Expedition samples, real work, tools, claims, inventory, cancel and return | No resource/XP dupes or world damage | BLOCKED — expedition not implemented |
| F12 | Renderer, textures, animation, localized text, all audio in client | No missing resources, correct presentation | NOT TESTED; full assets incomplete |
| F13 | Several companions; 30-min tick/load soak; concurrent actions | No performance/leak/packet regressions | NOT TESTED |
| F14 | Survival playtest and modpack compatibility | Safe gameplay and balancing | NOT TESTED |
| F15 | Minecraft GameTest | Automated runtime regression | BLOCKED — Gradle bootstrap; no registered GameTests authored |

## Four release gates
1. Build Success: BLOCKED for the corrected snapshot in this environment. The prior user-side full build failed at test discovery. No verified distribution artifact or SHA-256 JAR checksum is included.
2. Runtime Success: BLOCKED. No client or dedicated launch using this mod.
3. Functional Success: NOT PASSED. Pure-domain + static assets pass; in-game functionality NOT TESTED, many features not implemented.
4. Gameplay Validation: NOT TESTED. Do not use in main save.

No gate passed as a complete release gate. This report is not a production-ready certification.

## Subsequent user-side build evidence (before source-set fix)
User-provided Gradle log: compileJava, jar, compileTestJava and coreTest ran successfully; all 335464 assertions across seven suites passed. The standard Gradle test task failed because it did not discover framework-based tests. Full build gate FAIL for that attempt. The coreChecks source-set fix and GitHub Actions workflow included in this revision have not been executed through Gradle/GitHub Actions in this environment. No runtime or gameplay evidence has been added. The historical container results above remain unchanged.

## Repository-ready snapshot recheck
- `bash scripts/test-core.sh`: PASS, 335464 assertions, seven suites (`docs/core-test-recheck.log`).
- `python scripts/verify-assets.py`: PASS, both groups (`docs/asset-test-recheck.log`).
- `./gradlew --no-daemon clean build --stacktrace --console=plain`: BLOCKED, exit 1, DNS at wrapper download (`docs/build-recheck.log`, `docs/build-recheck.exit`).
- GitHub Actions: NOT TESTED, no repository write access / workflow run.

## P0 CI audit and build repair

The latest GitHub run at inspection was [Build #1](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53200888313) on `main` at `66f1f2776f776fc775d0df0251720368cb729e3c`. The supplied workspace already contained the source-set correction and a different workflow. On Linux and OpenJDK 21.0.13.1, the following checks were executed.

| ID | Check | Actual | Status |
|---|---|---|---|
| CI01 | Inspect latest GitHub Actions job | `Build with Gradle` failed with exit 1. The public job page requires sign-in for console output and both REST log endpoints returned HTTP 403. The tracked `build-local.log` in `66f1f27` independently records a Gradle `:test` discovery failure with the same source-set configuration. The exact CI stack trace is unavailable. | FAIL (job), BLOCKED (console logs) |
| CI02 | `bash scripts/test-core.sh` | 335,464 assertions passed across seven suites. | PASS |
| CI03 | `python scripts/verify-assets.py` | Both checks passed. Nine Vorbis tracks decoded without clipping. | PASS (static assets) |
| CI04 | Wrapper hash against Gradle releases and `./gradlew --version` | The original bootstrap JAR matched Gradle 8.14.x. The replacement JAR matches Gradle's published 9.2.1 wrapper hash `423cb469ccc0ecc31f0e4e1c309976198ccb734cdcbb7029d4bda0f18f57e8d9`. The wrapper launched Gradle 9.2.1. | PASS |
| CI05 | `./gradlew clean build --stacktrace --console=plain` with a writable copy of the Gradle cache | Exit 1 before build configuration. `FileLockContentionHandler` could not determine a wildcard IP because `NetworkInterface.getNetworkInterfaces` failed with `Socket creation failed: Operation not permitted`. CI on this revision, Gradle discovery, packaging and checksum are unverified. | BLOCKED |
| CI06 | `javac --release 21 -Xlint:deprecation` against the cached NeoForm 1.21.1 classes patched by NeoForge 21.1.269, plus their dependencies | All main sources compiled. Reported deprecations are `EventBusSubscriber.Bus.MOD` and `hasChunkAt(BlockPos)`. This check covers Java API linkage at compile time. | PASS |

## P0 covenant verification

Revision `0.1.0-alpha`, JDK 21.0.13.1 on Linux. The local fallback used the cached NeoForm/NeoForge 21.1.269 artifacts, JUnit Platform Console 1.11.4, and the loader's `forgeserverdev` GameTest launch configuration in a disposable world. The same sources are wired to `./gradlew runGameTestServer` in the repository. See [sanitized output](docs/p0-validation.log).

| ID | Check | Expected and actual result | Status |
|---|---|---|---|
| P0-BUILD | `./gradlew clean build --stacktrace --console=plain` | Gradle attempted to initialize with a writable cache. Exit 1 in `FileLockContentionHandler` due to socket creation restrictions before task configuration. | BLOCKED |
| P0-API | `javac --release 21 -Xlint:deprecation` on main, JUnit and GameTest sources against target artifacts | Compiled successfully with both observed API deprecations resolved. ModDevGradle 2.0.152 source was used to check the GameTest source set and run configuration API. | PASS |
| P0-CORE | `bash scripts/test-core.sh` | All 335,464 assertions in seven suites passed. | PASS |
| P0-ASSET | `python scripts/verify-assets.py` | 18 matching translations, 12 distinct skins, two item models and nine decoded Vorbis files passed static checks. | PASS |
| P0-JUNIT | JUnit Platform Console with the standard test sources | Two regression tests passed for reservation isolation, checked release, identity retention and token rotation. Gradle's `test` execution is blocked as reported above. | PASS |
| P0-GT1 | `rejectsStolenAndReplayedCovenants` | Full inventory, repeat login, two fake server owners, stolen letters, another owner's direct interaction, canceled spawn, retry, repeated use, recovery and stale-token rejection passed. | PASS |
| P0-GT2 | `preservesDownedIdentityWithoutRespawningMissingEntity` | Canceled and player damage caused no collapse. Fatal damage collapsed once, repeated lethal damage was rejected, and NBT reload preserved identity, name, skin, equipment, and the offline recovery timer. Retrying while the reserved entity was missing did not create another. | PASS |
| P0-GT3 | `readsLegacyLedgerAndPersistsReservationBeforePublication` | Legacy data loaded. A reservation and subsequent token rotation survived actual file writes and rereads. Malformed data, unsupported schema, a failed-read fallback and write failure all denied writes. | PASS |
| P0-RESTART | Stop the development GameTest server, launch it again against the same disposable world, and compare both saved ledger snapshots | Three existing credentials and three existing companion mappings remained byte-value equivalent in the decoded NBT. The second run passed all three tests and added three independent credentials and bonds. | PASS |
| P0-DIST | Package the mod, inspect its contents, compute a checksum, and launch the same artifact on client and dedicated server | Gradle failed before packaging. Runtime evidence above comes from development classes. | BLOCKED |
| P0-LIVE | Two connected users, LAN, hard interruption, cross-dimension duplicates, chunk unload, mod death-event compatibility, XP abuse and client playback | See the [P0 runtime plan](docs/P0_RUNTIME_TEST_PLAN.md). | NOT TESTED |

At the time of the sandbox run the release gates were Build Success **BLOCKED**, Runtime Success **BLOCKED** for the distribution JAR, Functional Success **NOT PASSED** beyond the named regressions, and Gameplay Validation **NOT TESTED**.

## P0 combat safety follow-up (local source patch)
- Baseline standalone core suite: PASS, 335464 assertions, seven suites. Baseline asset verification: PASS, 12 skins and nine Vorbis files.
- Clean Gradle attempt: BLOCKED, UnknownHostException services.gradle.org during wrapper download, before compilation.
- Patch: require living online same-level owner and same-level target for combat; clear invalid targets before vanilla tick. Existing target API signatures inspected in supplied NeoForge sources.
- Patched compilation, GameTests and runtime: NOT TESTED. No new distribution JAR.

## Skin revision recheck
Three consecutive standalone core and asset checks PASS (335464 assertions per run, 12 skins, 9 audio files). Regeneration produced identical SHA-256 for all 12 skins. Clean Gradle build BLOCKED at wrapper network download; Minecraft rendering and combat integration NOT TESTED. Front UV preview inspected; aesthetic quality remains subjective. Existing IDs preserved. No new JAR.

## GeckoLib prototype
- PASS: standalone core suite 335464 assertions; existing asset verifier; verify-geo.py structural checks (12 textures, 6 geometry layouts). These do not compile or render GeckoLib.
- BLOCKED: clean Gradle build (DNS failure downloading Gradle); Cloudsmith also not reachable. GeckoLib Java signatures not checked against downloaded binary/source.
- NOT TESTED: client rendering, animation, dedicated server, equipment rendering, nameplate, gameplay. No new JAR.

## P0 GeckoLib safety patch (2027-01-02)
- PASS: `bash scripts/test-core.sh`, 335464 assertions / 7 pure Java suites.
- PASS: `python scripts/verify-assets.py` and `python scripts/verify-geo.py`, 12 geometry textures, 6 layouts, 9 audio files.
- BLOCKED: `bash gradlew clean build --stacktrace`, exit 1, UnknownHostException services.gradle.org before compilation.
- NOT TESTED: new owner lifecycle AI gate, recovery pause across dimensions/death, CI changes, client/dedicated rendering and GameTests. Evidence in docs/patch-p0-evidence/.

## Post-merge build and P0 landing safety

Minecraft 1.21.1, NeoForge 21.1.269, GeckoLib 4.7.5 and JDK 21. Build and test validation for subsequent changes runs in GitHub Actions.

| ID | Revision / reproduction | Actual | Status |
|---|---|---|---|
| CI-OLD | GitHub Actions run 53200888313, authenticated build log | Gradle `:test` failed because no tests were discovered. The standalone suite passed 335,464 assertions in that run. | FAIL (historical) |
| CI-MAIN | GitHub Actions run 53210432161 on `a51a5ce` | Static assets, clean build, development GameTests and the distribution inspection and checksum step passed. GitHub listed the alpha artifact and build logs. | PASS |
| MAIN-ARCHIVE | Inspect the prior local clean build of `a51a5ce` | The JAR contained compiled classes, all 54 source assets and the expected NeoForge and GeckoLib metadata. The archive contained no GameTest classes or fixture. SHA-256 `18f054cea2108df9cb751f6b13a17ed45044a6ebebe31e0a481d80b2b932380d`. | PASS |
| LANDING | GitHub Actions run 53230647933 on `919338b` | Clean build, standalone suite, assets, and the development GameTest suite passed. The new GameTest covers rejecting hazardous landings before reserving an identity or consuming the letter. | PASS |
| LANDING-ARTIFACT | Inspect and checksum the packaged alpha in the same CI run | GitHub reports success for distribution inspection, SHA-256 verification, and alpha artifact upload. | PASS |
| CI-CACHED | [GitHub Actions run 53231320299](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53231320299) on `a59c895` | The job logged a Gradle cache hit and successful restore. The build and all four required GameTests passed, and GitHub listed the alpha distribution and log artifacts. | PASS |
| VOID-WAIT | [GitHub Actions run 53231839913](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53231839913) on `bbac6d9` | The downed companion stayed eight blocks below the build limit with zero movement and its AI paused. Its entity identity and recovery timer were preserved while its owner was unavailable. All five required GameTests passed. | PASS |
| VOID-BUILD | Clean build and distribution checks in the same CI run | The standalone core suite passed 335,464 assertions. Asset validation, Gradle build, and JAR checksum verification passed. GitHub uploaded the alpha JAR and logs. | PASS |
| COMBAT-XP | [GitHub Actions run 53272502091](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53272502091) on `addb599` | `awardsXpOnlyForConfirmedMeleeKills` observed zero XP for a canceled death, 15 XP for a confirmed kill, and no additional XP during the cooldown. All six required GameTests passed. | PASS |
| COMBAT-BUILD | Clean build and distribution checks in the same CI run | The standalone core suite passed 335,464 assertions. Asset validation, Gradle build, and JAR checksum verification passed. GitHub uploaded the alpha JAR and logs. | PASS |
| DISTRIBUTION | [GitHub Actions run 53273285569](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53273285569) on `6904628` | The clean build, 335,464 core assertions, and six required GameTests passed. The distribution audit matched 15 production classes and 55 resources. `sha256sum -c` reported `OK`. The job uploaded the alpha JAR, checksum and logs. The workflow grants `contents: read`, retains artifacts for 14 days, and runs log upload via `always()`. | PASS |
| SAFE-WAKE | [GitHub Actions run 53273597705](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53273597705) on `83756c7` | The build passed, but the recalled companion stayed downed on safe ground when `NoAI` prevented it from landing. GitHub uploaded the logs and skipped distribution and checksum generation. | FAIL |
| DOWNED-PHYSICS | [GitHub Actions run 53274261463](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53274261463) on `7b942b2` | The downed companion landed on magma and stayed downed. The seal relocated it, and it then woke on safe ground at full health with the same UUID. All eight required GameTests passed. | PASS |
| COMBAT-FRIENDLY | Same run on `7b942b2` | A player-owned arrow with no causing entity on its damage source did not reduce companion HP. An owned mock hostile mob was rejected by targeting and melee. | PASS |
| SOUL-COLLAPSE-BASE | Same run on `7b942b2` | Fatal generic damage applied 100 ticks of Darkness to the owner without changing owner HP. Repeat damage and companion NBT reload did not replay Darkness. | PASS |
| DOWNED-BUILD | Same run on `7b942b2` | The clean build, 335,464 core assertions, assets and JAR audit passed. CI matched 16 production classes and 55 resources, verified the checksum, and uploaded the alpha JAR and logs. | PASS |
| SOUL-COLLAPSE | [GitHub Actions run 53274915598](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53274915598) on `a48762e` | Vanilla `/kill` collapsed the companion and applied 100 ticks of Darkness. Owner health, bond and equipment were preserved. Repeat damage and reload did not replay Darkness. | PASS |
| SOUL-SESSION | Manual client, dimension change, logout/login and respawn | The server now binds pending damage to the owner session. The client resets the overlay at player lifecycle events. Packet timing and rendering are unverified. | NOT TESTED |
| PORTAL-REJECT | [GitHub Actions run 53274482090](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53274482090) on `300efb6` | Portal and command transfer calls were rejected. The same UUID, entity, position and equipment remained in the source dimension. The clean build and nine required GameTests passed, and CI verified the JAR checksum. | PASS |
| MISSING-LEDGER | [GitHub Actions run 53274708265](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53274708265) on `5065e4e` | After deleting the bound world's ledger, the GameTest could not issue a new credential or create a replacement file. Restoring the original file returned the same companion UUID. The clean build, nine required GameTests and checksum verification passed. | PASS |
| ORPHAN-DEATH | Same run on `a48762e` | The unauthorized companion rejected damage and retained its equipment after a direct death call and an external zero-health transition. The clean build, ten required GameTests, distribution audit and SHA-256 verification passed. | PASS |
| COVENANT-INTERACT | [GitHub Actions run 53275931326](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53275931326) on `beb1eab` | Another owner could neither rename nor leash the companion through `Player.interactOn`. Credential rotation preserved the other owner's seal. | PASS |
| COVENANT-INTERACT-FIXTURE | [Interaction CI run](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53275136001) and [dimension CI run](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53275364348) | One required GameTest failed in both runs. The new name tag and lead checks passed, but the test left the lead in the second owner's hand before asserting that credential rotation preserved their seal. Both runs retained logs and skipped packaging. The fixture now restores the seal before checking credential rotation. | FAIL |
| COVENANT-DIMENSION | Same run on `beb1eab` | The dimension persisted with the reservation. Invalid dimensions locked the ledger, a schema 1 bond kept its UUID, and a second entity with the same UUID in the Nether disabled authority until removed. | PASS |
| SOUL-STATUS | Same run on `beb1eab` | Server snapshots reported the actual paused timer, completed recovery and unavailable status for a missing entity. | PASS |
| SOUL-HUD | Launch the packaged client with a loaded and unloaded companion | HUD rendering and packet delivery to a real client remain pending. | NOT TESTED |
| COVENANT-DISCARD | Same run on `beb1eab` | Ordinary discard retained the same downed companion and equipment. A hard removal blocked another summon. All ten required GameTests passed, along with the clean build, distribution audit and checksum. | PASS |
| RESOURCE-JOURNAL | [GitHub Actions run 53276408392](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53276408392) on `dfc3e0f` | Sample teaching required the rightful owner and a supported held stack. It preserved the stack, awarded no XP and retained the journal after NBT reload. All eleven required GameTests, the clean build and checksum verification passed. | PASS |
| RESOURCE-SURVEY | [GitHub Actions run 53277447562](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53277447562) on `decb007` | An occluded ore could not be recorded. The sighting of an exposed ore persisted across NBT reload. A repeat survey left the block, sample count and sighting count unchanged. | PASS |
| COMPANION-PACK | [GitHub Actions run 53277028188](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53277028188) on `e8ea3e2` | Owner authorization, cursor restrictions, both sides of a transfer in one player NBT reload, full-inventory remainder, expansion and retrieval passed. CI passed the clean build, twelve required GameTests and verified the JAR checksum. | PASS |
| COMBAT-REACH | [GitHub Actions run 53277666576](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53277666576) on `ee71ae2` | Direct hits outside melee reach failed. Stay rejected a distant target, owner death cleared the target, and confirmed melee XP rules passed. The clean build, twelve required GameTests and checksum verification passed. | PASS |
| COMPANION-HOME | [GitHub Actions run 53278055826](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53278055826) on `e241991` | Another owner could not change the home. The location persisted across NBT reload, recall rejected magma, and the same companion stayed at home after safe support was restored. The clean build, thirteen required GameTests and SHA-256 verification passed. | PASS |
| EXPEDITION-PROTECTION | `expeditionPreviewDeniesProtectedAndUnverifiedSources` | Check home radius, disabled work, unverified claim and origin, an integration veto, and a verified read-only result without changing the block, sample or XP. Third-party split claims and actual block break events remain pending. | NOT TESTED |
| EXPEDITION-ASSETS | [GitHub Actions run 53278620675](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53278620675) on `a86eb04` | The validator treated the dynamic worksite translation prefix as a missing literal key. CI stopped before compilation and uploaded logs. The messages now declare their full translation keys for validation. | FAIL |
| SCOUT-EXPEDITION | `scoutExpeditionWalksAndReportsWithoutGathering` | Check one active mission, NBT reload of the task, actual walking and return, source observation and history, and unchanged blocks, inventory and XP. Waiting for GitHub Actions. | NOT TESTED |
| SCOUT-START | [GitHub Actions run 53279309458](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53279309458) on `bda32e5` | Compilation passed. The scout GameTest failed because the start command returned `0` before walking. The updated fixture checks authorization and the worksite separately, and the command can consider adjacent safe approach points. | FAIL |
| SOUL-ACCESSIBILITY | Packaged client pulse, audio and status validation | Session, owner and cycle checks plus client intensity and audio controls are implemented. Actual rendering, playback and effect replay across reconnect are pending. | NOT TESTED |
| SOUL-DARKNESS-OPTIONS | `collapseAppliesDarknessOnceWithoutDamagingOwner` | Check that a stronger external effect is preserved and server duration zero suppresses Darkness while the companion still collapses. Waiting for GitHub Actions. | NOT TESTED |
| OFFLINE-CLIENT | Launch the packaged alpha in a fresh NeoForge singleplayer world | Manual client startup, rendering, playback, and offline survival remain pending. | NOT TESTED |

CI evidence: [original failure](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53200888313), [post-merge build](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53210432161), and [P0 landing build](https://github.com/thirteenalter/eternal-friends-ai/actions/runs/53230647933).
