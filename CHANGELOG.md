# 0.1.0-alpha — source snapshot, not a release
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
