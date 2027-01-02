# Minecraft Agent Skills — local reference notes
Upstream: https://github.com/Jahrome907/minecraft-agent-skills (MIT, Jahrome907).
Reviewed 2027-01-02: README and portions of minecraft-modding, minecraft-testing, minecraft-resource-pack, minecraft-ci-release SKILL.md. This is a local summary, not a full upstream mirror or native skill installation.

The available local `SKILL.md` files for the four skills above were compared byte-for-byte with upstream commit [24db50c](https://github.com/Jahrome907/minecraft-agent-skills/tree/24db50c199f6fb88c538c5685c514d5925ab3d13). Consult the matching upstream files when a checkout lacks the local skill bundle.

- Modding: identify loader and pinned versions first; use project Gradle tasks, runClient, runServer and configured GameTests. Do not mix newer API examples with 1.21.1.
- Testing: separate pure Java tests from actual Minecraft GameTests and dedicated runtime tests; static validators do not prove compilation or runtime behavior.
- Assets: 1.21.1 resource pack format 34; validate texture/model/sound paths and metadata against target version. GeckoLib requires separate version-specific verification.
- CI: preserve existing release destinations and version conventions, least privilege, no committed tokens, verify primary distribution and checksum; publish only with approval. Review immutable action pins before upgrading.

Read the relevant upstream skill and its referenced files when these notes do not cover the task. Cache verified copies locally when available; never execute upstream scripts without review. Project AGENTS.md and master prompt govern version and safety constraints.
