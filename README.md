# Eternal Friends AI — 0.1.0-alpha (alpha)

**Build alpha untuk singleplayer offline.** Pasang JAR Eternal Friends AI dan GeckoLib di folder `mods` client NeoForge. Gunakan world baru. Status build, GameTest, dan pengujian client ada di `TEST_REPORT.md`.

## Target yang dipertahankan dari template pengguna
- Minecraft Java Edition 1.21.1, NeoForge 21.1.269 (metadata menerima >=21.1.269, <21.2), Java 21.
- Gradle Wrapper 9.2.1, ModDevGradle 2.0.152, Parchment 2024.11.17 untuk 1.21.1 (Mojang mappings + parameter docs).
- Mod ID `eternalfriends`, package `com.thirteenalter.eternalfriends`, author `thirteenalter`.
- GeckoLib 4.7.5 untuk NeoForge 1.21.1 diperlukan saat bermain. [Unduh GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib/files/6300797).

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

## Smoke test singleplayer
1. Buat instance baru Minecraft 1.21.1, NeoForge 21.1.269, dan Java 21. Pasang JAR alpha beserta GeckoLib 4.7.5 di folder `mods`, lalu buat world uji.
2. Buat world baru. Pastikan surat muncul sekali, logout/login, dan periksa inventory. Klik kanan surat untuk pendamping laki-laki; Shift+klik kanan untuk perempuan. Ini kontrol sementara, bukan GUI final.
3. Klik kanan companion atau seal untuk status aktual. Shift+klik kanan companion untuk follow/stay. Shift+klik kanan seal untuk recall pendamping yang termuat di dimensi yang sama, termasuk saat downed. Pendamping bangun setelah timer pemulihan habis dan tanah aman. Jika pendamping tidak termuat, kembali ke lokasi terakhirnya.
4. Saat dekat pendamping yang aktif, pegang contoh resource dan gunakan `/eternalfriends learn`. Arahkan pandangan ke blok sumber yang terlihat sambil memegang contoh tersebut, lalu gunakan `/eternalfriends survey`. Gunakan `/eternalfriends journal` untuk daftar resource dan `/eternalfriends journal minecraft:raw_iron` untuk contoh catatan penampakan. Proses ini tidak mengambil contoh atau menambang blok.
5. Gunakan `/eternalfriends inventory` dalam jarak enam blok dari pendamping untuk membuka tas 27 slot. Shift-klik untuk memindahkan barang. Tas berkembang permanen ke 54 slot saat pendamping mencapai level 50.
6. `/eternalfriends recover` mengganti surat/seal hilang dengan kredensial baru jika item sah tidak ada di inventory. Salinan lama seharusnya tidak dapat digunakan; tidak menghapus salinan fisik dalam chest.
7. Uji companion terhadap monster; damage valid semestinya memberi pulse, lethal damage semestinya menyebabkan downed dan Darkness 100 tick pada pemilik. Default recovery 900 tick (45 detik pada 20 TPS), dijeda jika pemilik offline atau entity tidak tick. Jangan menganggap ini telah terverifikasi di game.
8. Gunakan `/eternalfriends home set` saat dekat pendamping aktif untuk menetapkan rumah yang aman. Gunakan `/eternalfriends home recall` agar pendamping kembali dan tetap di sana selama rumah masih termuat di dimensi yang sama.
9. Gunakan `/eternalfriends worksite set` di luar radius rumah saat berada dekat pendamping. Pegang contoh yang sudah dipelajari, lihat blok sumber, lalu gunakan `/eternalfriends worksite check` untuk memeriksa izin. Semua jenis pengumpulan masih dinonaktifkan.
10. Setelah mencatat penampakan di area kerja, pegang contoh yang sama dan gunakan `/eternalfriends expedition scout`. Pendamping berjalan untuk memeriksa sumber lalu kembali tanpa menambangnya. Gunakan `/eternalfriends expedition` untuk status atau `/eternalfriends expedition cancel` untuk membatalkan.
11. Untuk uji multiplayer gunakan dua akun pada world terpisah dan ikuti matrix dalam TEST_REPORT.md. Jika crash, simpan `logs/latest.log`, `crash-reports` dan hash JAR.

Server config di `<world>/serverconfig/eternalfriends-server.toml` mengatur durasi recovery, Darkness, dan izin ekspedisi. Pengaturan client di `config/eternalfriends-client.toml` mencakup `soulPulseIntensity`, `heartbeatVolume`, `reducedMotion`, `criticalHealthWarning`, `recoveryNotifications`, dan `recoveryHud`. Atur intensitas atau volume ke `0` untuk mematikannya. Darkness tetap diatur oleh `collapseDarknessTicks` di sisi server. Lokasi file dan tampilan client masih menunggu validasi runtime.

## Source map
`core`: progression, recovery, ledger (unit tested). `Companion`: entity and basic AI. `CovenantData` / `CovenantItem` / `ServerEvents`: persistence and ownership. `Resonance` / `ClientEvents`: S2C pulse, renderer. `scripts`: standalone core tests, asset generation and verification. `docs`: exact master prompt, logs, audio manifest, API references. `KNOWN_ISSUES.md`: scope and hazards. `TEST_REPORT.md`: evidence and manual cases.

Aset original procedural: 12 skin (64×64), 2 item texture (surat 6 frame), 9 Vorbis effects. Belum ada musik/vokal, rendering atau playback test. Regenerasi/validasi opsional: Python 3 + Pillow + NumPy + FFmpeg/FFprobe. `python scripts/generate-assets.py`; `python scripts/verify-assets.py`.

## Licenses
Metadata memakai All Rights Reserved sesuai template. Template license disimpan di `TEMPLATE_LICENSE.txt`. Minecraft/NeoForge/Gradle tidak dipaketkan di mod source selain wrapper resmi dari ZIP pengguna. Tidak ada aset Minecraft yang disalin; renderer memakai model vanilla yang tersedia saat runtime. Python libraries/FFmpeg hanya alat produksi, tidak disertakan. Lihat docs/DEPENDENCIES.md.

## GitHub CI
The workflow `.github/workflows/build.yml` validates existing assets, runs the clean build and GameTests, and inspects the alpha JAR before computing its checksum and uploading it. The first GitHub run failed on the earlier workflow. See `TEST_REPORT.md` for evidence and the [P0 runtime plan](docs/P0_RUNTIME_TEST_PLAN.md) for verifying the packaged mod.

### Model GeckoLib
Model `geo/royal_*.geo.json` bisa diperiksa di Blockbench melalui importer GeckoLib atau Bedrock dengan tekstur PNG yang sesuai di `textures/geo`. GitHub Actions menjalankan build dan pemeriksaan geometri. Render di client masih perlu diuji.
