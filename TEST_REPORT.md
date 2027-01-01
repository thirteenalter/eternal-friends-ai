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

Total: 335,464 pure-domain assertions in seven suites; two asset validation groups. Does not imply integration or 100% code coverage. No NeoForge classes were compiled. `javac --release 21 -Xlint:all -Werror` compiled only core/test classes.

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
1. Build Success: BLOCKED. No distribution artifact or SHA-256 JAR checksum.
2. Runtime Success: BLOCKED. No client or dedicated launch using this mod.
3. Functional Success: NOT PASSED. Pure-domain + static assets pass; in-game functionality NOT TESTED, many features not implemented.
4. Gameplay Validation: NOT TESTED. Do not use in main save.

No gate passed as a complete release gate. This report is not a production-ready certification.
