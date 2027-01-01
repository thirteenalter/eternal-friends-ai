# Build dependencies and references
Target versions are Minecraft 1.21.1, NeoForge 21.1.269, Gradle wrapper 9.2.1, ModDevGradle 2.0.152, Parchment 2024.11.17 for Minecraft 1.21.1, and JDK 21. The regression suite uses JUnit Jupiter 5.11.4 (EPL-2.0) only for tests. Target APIs were checked in the cached NeoForm and NeoForge sources and compiled classes. A fresh Gradle dependency resolution and the transitive license audit remain pending.

References consulted for selected APIs (not proof of exact 21.1.269 compilation):
- https://docs.neoforged.net/docs/1.21.1/items/
- https://docs.neoforged.net/docs/1.21.1/networking/
- https://docs.neoforged.net/docs/1.21.1/concepts/events/
- https://mappings.dev/1.21.1/net/minecraft/world/entity/LivingEntity.html
- https://mappings.dev/1.21.1/net/minecraft/world/entity/PathfinderMob.html
- https://mappings.dev/1.21.1/net/minecraft/world/item/component/CustomData.html
- https://mappings.dev/1.21.1/net/minecraft/client/renderer/entity/HumanoidMobRenderer.html
- https://mappings.dev/1.21.1/net/minecraft/client/renderer/entity/LivingEntityRenderer.html
- https://lexxie.dev/neoforge/1.21.1/net/neoforged/neoforge/client/event/RegisterGuiLayersEvent.html

Official projects: https://neoforged.net/ ; https://github.com/neoforged/ModDevGradle ; https://gradle.org/ ; https://parchmentmc.org/ . Template license retained in TEMPLATE_LICENSE.txt. No third-party code or game assets intentionally bundled other than user's generator-provided wrapper/template. Original procedural assets generated via included script. Optional production dependencies Pillow (HPND), NumPy (BSD-3-Clause), FFmpeg (build-specific LGPL/GPL), not redistributed here. Minecraft is subject to Mojang's terms; NeoForge LGPL-2.1 and Gradle Apache-2.0 upstream licenses apply to respective components. Exact dependency audit must be performed after successful resolution.
