# Eternal Friends AI — 0.1.0-alpha (alpha)

**Build alpha untuk pengembangan.** Snapshot ini memisahkan suite Java mandiri ke source set `coreChecks` agar task `test` bisa menjalankan discovery reguler. Clean build Gradle lulus pada commit `3f9310e`, termasuk discovery JUnit dan suite inti. Pengujian JAR distribusi pada client dan dedicated server masih diperlukan. Gunakan world uji yang terpisah untuk validasi.

## Target yang dipertahankan dari template pengguna
- Minecraft Java Edition 1.21.1, NeoForge 21.1.269 (metadata menerima >=21.1.269, <21.2), Java 21.
- Gradle Wrapper 9.2.1, ModDevGradle 2.0.152, Parchment 2024.11.17 untuk 1.21.1 (Mojang mappings + parameter docs).
- Mod ID `eternalfriends`, package `com.thirteenalter.eternalfriends`, author `thirteenalter`.
- Tidak menambahkan dependency mod eksternal. Aset diproduksi lokal; tidak memerlukan Python untuk memainkan/build dengan aset yang sudah dibuat.

## Reproduksi pada Windows (PowerShell)
Ekstrak seluruh ZIP ke folder baru. Buka PowerShell di folder yang berisi `gradlew.bat`. Pastikan JDK 21 dan internet tersedia.

```powershell
java -version
javac -version
powershell -ExecutionPolicy Bypass -File .\scripts\test-core.ps1
.\gradlew.bat --no-daemon clean build --stacktrace 2>&1 | Tee-Object build-local.log
$LASTEXITCODE
```

Jika exit code bukan 0, **jangan gunakan file dari build/libs**. Kirim `build-local.log` dan versi Java untuk diagnosis. Jika sukses, output yang diharapkan: `build/libs/eternalfriends-0.1.0-alpha-mc1.21.1-neoforge.jar`. Nama tersebut adalah konfigurasi target, bukan file yang telah dihasilkan. Jalankan `Get-FileHash .\build\libs\eternalfriends-0.1.0-alpha-mc1.21.1-neoforge.jar -Algorithm SHA256` setelah build sukses.

Linux/macOS: `bash scripts/test-core.sh`, `./gradlew clean build --stacktrace`, lalu `./gradlew runGameTestServer --stacktrace`. Gradle menjalankan JUnit dan suite inti saat build. GameTest memakai world khusus di `run/gametest`. Setelah validasi berhasil, periksa isi JAR dan jalankan `sha256sum build/libs/*.jar` (macOS: `shasum -a 256`).

## Jika build berhasil: smoke test (belum dilakukan)
1. Buat instance baru Minecraft 1.21.1 NeoForge 21.1.269 + Java 21. Jangan gunakan save utama. Pasang JAR hasil build pada `mods` client. Untuk server, pasang JAR yang sama pada server NeoForge dan semua client. Jangan menginstal source ZIP.
2. Buat world baru. Pastikan surat muncul sekali, logout/login, dan periksa inventory. Klik kanan surat untuk pendamping laki-laki; Shift+klik kanan untuk perempuan. Ini kontrol sementara, bukan GUI final.
3. Klik kanan companion atau seal untuk status aktual. Shift+klik kanan companion untuk follow/stay. Shift+klik kanan seal untuk recall jika companion aktif, termuat, dan berada pada dimensi yang sama. Jika tidak termuat, kembali ke lokasi terakhirnya. Tidak ada spawn pengganti otomatis.
4. `/eternalfriends recover` mengganti surat/seal hilang dengan kredensial baru jika item sah tidak ada di inventory. Salinan lama seharusnya tidak dapat digunakan; tidak menghapus salinan fisik dalam chest.
5. Uji companion terhadap monster; damage valid semestinya memberi pulse, lethal damage semestinya menyebabkan downed dan Darkness 100 tick pada pemilik. Default recovery 900 tick (45 detik pada 20 TPS), dijeda jika pemilik offline atau entity tidak tick. Jangan menganggap ini telah terverifikasi di game.
6. Untuk uji multiplayer gunakan dua akun pada world terpisah dan ikuti matrix dalam TEST_REPORT.md. Jika crash, simpan `logs/latest.log`, `crash-reports` dan hash JAR.

Server config di `<world>/serverconfig/eternalfriends-server.toml` diharapkan dibuat oleh NeoForge setelah world dimuat. Nama/lokasi ini belum diuji. Pengaturan: recoveryTicks (600–1200), collapseDarknessTicks (0–200), soulPulse, soulAudio, defendAgainstMonsters, milestoneAura. Belum ada menu aksesibilitas client.

## Source map
`core`: progression, recovery, ledger (unit tested). `Companion`: entity and basic AI. `CovenantData` / `CovenantItem` / `ServerEvents`: persistence and ownership. `Resonance` / `ClientEvents`: S2C pulse, renderer. `scripts`: standalone core tests, asset generation and verification. `docs`: exact master prompt, logs, audio manifest, API references. `KNOWN_ISSUES.md`: scope and hazards. `TEST_REPORT.md`: evidence and manual cases.

Aset original procedural: 12 skin (64×64), 2 item texture (surat 6 frame), 9 Vorbis effects. Belum ada musik/vokal, rendering atau playback test. Regenerasi/validasi opsional: Python 3 + Pillow + NumPy + FFmpeg/FFprobe. `python scripts/generate-assets.py`; `python scripts/verify-assets.py`.

## Licenses
Metadata memakai All Rights Reserved sesuai template. Template license disimpan di `TEMPLATE_LICENSE.txt`. Minecraft/NeoForge/Gradle tidak dipaketkan di mod source selain wrapper resmi dari ZIP pengguna. Tidak ada aset Minecraft yang disalin; renderer memakai model vanilla yang tersedia saat runtime. Python libraries/FFmpeg hanya alat produksi, tidak disertakan. Lihat docs/DEPENDENCIES.md.

## GitHub CI
The workflow `.github/workflows/build.yml` validates existing assets, runs the clean build and GameTests, and inspects the alpha JAR before computing its checksum and uploading it. The first GitHub run failed on the earlier workflow. See `TEST_REPORT.md` for evidence and the [P0 runtime plan](docs/P0_RUNTIME_TEST_PLAN.md) for verifying the packaged mod.

### Experimental GeckoLib source
Requires GeckoLib NeoForge 1.21.1 version 4.7.5 on client and server (https://www.curseforge.com/minecraft/mc-mods/geckolib/files/6300797). This source is not a verified build. Run `python scripts/generate-geo.py`, `python scripts/verify-geo.py`, then `./gradlew clean build --stacktrace` and `./gradlew runGameTestServer` in a network-enabled Java 21 environment. Import `geo/royal_*.geo.json` into Blockbench using the appropriate GeckoLib/Bedrock geometry importer and load matching `textures/geo` PNG. Test on disposable worlds only.
