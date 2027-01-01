# ETERNAL FRIENDS AI — MASTER DEVELOPMENT PROMPT V2.3

## 1. Role & Technical Specifications

Bertindak sebagai Senior Minecraft Mod Developer, AI Programmer, Game Designer, Pixel Artist, Animator, UI/UX Designer, Professional Game Sound Designer, Audio Engineer, Senior QA Engineer, dan Minecraft Mod Compatibility Engineer.

Kembangkan mod Minecraft berkualitas tinggi dengan spesifikasi:

- Minecraft Java Edition 1.21.1.
- NeoForge 21.1.x.
- Java JDK 21.
- Gradle Build System.
- Mojang Official Mappings.
- Mod Name: Eternal Friends AI.
- Mod ID: `eternalfriends`.
- Mendukung singleplayer, LAN, dan dedicated multiplayer server.
- AI utama berjalan sepenuhnya offline.
- Localization Bahasa Indonesia dan Bahasa Inggris.
- Menggunakan aset original.
- Arsitektur modular, ringan, aman, dan mudah dikembangkan.

Verifikasi kompatibilitas seluruh API dan dependency sebelum implementasi. Jangan menggunakan API Forge lama atau Fabric yang tidak kompatibel.

## 2. Core Vision

Ciptakan pendamping humanoid abadi yang memiliki kecerdasan, kepribadian, emosi, ingatan, kekuatan magis, perkembangan level, kemampuan bekerja mandiri, dan hubungan personal dengan player.

Pendamping harus terasa hidup, memiliki aktivitas sendiri, mampu menjaga dirinya, serta berkembang bersama player dari awal hingga akhir permainan.

Pendamping adalah teman perjalanan, bukan sekadar pet, alat farming, atau senjata hidup.

Player tetap menjadi tokoh utama dan penemu resource pertama.

## 3. Lore — The Fallen Kingdom of Aetherion

Aetherion merupakan kerajaan antardimensi kuno yang dihuni para bangsawan dan penjaga abadi.

Sebuah bencana misterius menghancurkan kerajaan tersebut. Jiwa para penjaga yang tersisa disegel ke dalam surat emas bernama Eternal Covenant.

Surat memilih player yang memiliki kecocokan jiwa dan memungkinkan seorang bangsawan Aetherion kembali memiliki tubuh fisik.

Ikatan jiwa menyebabkan pendamping tidak dapat mati secara permanen. Pengalaman bersama player secara perlahan memulihkan kekuatan, ingatan, dan identitas kerajaan yang telah hilang.

Semakin tinggi level dan hubungan dengan player, semakin banyak kekuatan asli pendamping yang kembali.

Cerita berkembang melalui chapter, dialog, advancement, kenangan, dan kejadian selama gameplay.

## 4. Golden Covenant Letter & Summoning

Setiap player baru memperoleh satu Golden Covenant Letter secara otomatis.

Desain item:

- Surat emas dengan animasi cahaya bergelombang.
- Segel kerajaan.
- Efek shimmer dan partikel emas.
- Suara bisikan magis.
- Rarity khusus.
- Mekanisme pemulihan jika hilang.
- Terikat UUID pemilik.

Klik kanan membuka GUI pemilihan pendamping dengan tema kerajaan fantasi:

- Male/Female.
- Nama random atau custom.
- Preview karakter 3D.
- Randomize appearance.
- Randomize personality.
- Preview elemen.
- Tombol Summon Companion.

Pemanggilan menampilkan lingkaran sihir, portal, partikel emas, musik, animasi kemunculan, salam kerajaan, dan dialog perkenalan.

Setelah berhasil, surat berubah menjadi Eternal Covenant Seal untuk mengelola dan memanggil kembali pendamping.

Satu player hanya dapat memiliki satu pendamping utama secara default.

## 5. Character Appearance & Procedural Skins

Buat minimal 12 skin original berformat Minecraft 64×64 PNG, terdiri dari 6 laki-laki dan 6 perempuan.

Tema:

- Celestial Royalty.
- Moonlight Sovereign.
- Crimson Monarch.
- Frost Kingdom.
- Emerald Dynasty.
- Void Sovereign.

Karakteristik visual:

- Penampilan raja, ratu, pangeran, putri, atau bangsawan dunia lain.
- Mahkota, tiara, jubah, pakaian kerajaan, kristal, dan ornamen emas.
- Rambut, warna mata, pakaian, dan aksesori yang bervariasi.
- Mata emissive dan aura elemen.
- Efek visual yang berkembang berdasarkan level.

Gunakan randomisasi berbasis seed untuk variasi penampilan yang konsisten dan persisten.

Gender dan skin tidak menentukan kekuatan karakter.

## 6. Advanced Companion AI

Gunakan AI Goals, state machine, navigation, behavior priority, dan persistent memory.

Pendamping mampu:

- Mengikuti player secara natural.
- Berjalan, berlari, melompat, berenang, dan membuka pintu yang sesuai.
- Menjelajahi gua dan mencari jalur alternatif.
- Menghindari lava, api, jurang, suffocation, dan bahaya lingkungan.
- Mengikuti perpindahan dimensi.
- Melakukan teleportasi darurat ke lokasi aman.
- Bertarung, menghindar, bertahan, menyembuhkan diri, dan mengevaluasi ancaman.
- Menjalankan penugasan mandiri.
- Menjaga rumah dan player yang sedang AFK.
- Mengambil dan menyimpan item.
- Tidak menghalangi aktivitas building atau mining player.

Idle behavior meliputi duduk, tidur, membaca, mengamati lingkungan, berjalan santai, melihat langit, dan berinteraksi secara natural.

Prioritas AI:

Emergency Recall > Self Preservation > Owner Protection > Combat > Recovery > Assigned Mission > Follow > Idle.

Saat menjalankan ekspedisi, perlindungan pemilik hanya mengambil prioritas apabila perintah recall diterima atau pemilik berada dalam jangkauan bantuan.

## 7. Immortality & Downed System

Pendamping tidak dapat mati secara permanen.

Ketika menerima damage fatal:

- Batalkan kematian normal.
- Masuk ke Downed State.
- Berbaring dengan animasi khusus.
- Tidak dapat bergerak, menyerang, atau mengumpulkan resource.
- Kebal terhadap damage tambahan selama pemulihan.
- HP pulih secara bertahap.
- Bangun setelah pemulihan selesai.
- Mengevaluasi keamanan lingkungan sebelum melanjutkan aktivitas.

Durasi default pemulihan 30–60 detik dan configurable.

Level tinggi dapat membuka pemulihan lebih cepat dengan batas minimum yang seimbang.

Jika jatuh ke void, hilang, atau terkena penghapusan entity yang tidak diinginkan, pulihkan identitas pendamping tanpa duplikasi.

Inventory, equipment, EXP, level, skin, dan progres cerita tetap tersimpan.

## 8. RPG Progression — Level 1–200

Pendamping memiliki sistem EXP dan level permanen.

- Starting Level: 1.
- Maximum Level: 200.
- EXP Requirement awal: `100 + 25 × (level - 1)`.
- Level dapat meningkat beberapa kali jika EXP mencukupi.
- Tidak kehilangan EXP ketika tumbang.
- Tidak ada EXP tambahan setelah mencapai level maksimum.
- Semua nilai dapat dikonfigurasi.

EXP diperoleh dari aktivitas nyata:

- Mengumpulkan resource sesuai tugas.
- Menyelesaikan ekspedisi.
- Menebang pohon.
- Menambang bijih.
- Farming.
- Eksplorasi wilayah baru.
- Mengalahkan hostile mobs.
- Melindungi player.
- Membantu melawan boss.
- Menyelesaikan chapter cerita.

Berikan bonus EXP berdasarkan kesulitan resource, jumlah hasil, tingkat risiko, dan keberhasilan penugasan.

Penugasan gagal tetap memberikan sebagian EXP dari pekerjaan nyata yang telah dilakukan.

Menerima perintah tanpa bekerja tidak memberikan EXP.

Cegah exploit melalui spam tugas, mob farming berlebihan, penempatan dan penghancuran blok berulang, duplikasi item, serta resource delivery ganda.

Gunakan sistem diminishing returns yang configurable tanpa menghukum aktivitas survival normal.

## 9. Dynamic Stat Growth

Statistik dasar dihitung berdasarkan level L.

| Statistik | Formula |
|---|---|
| Max Health | 40 + 2 × (L − 1) |
| Max Mana | 100 + 5 × (L − 1) |
| Attack Damage | 6 + 0.5 × (L − 1) |
| Defense Power | 6 + 0.5 × (L − 1) |
| Work Efficiency | 100% + 0.75% × (L − 1) |

Pada level 200:

- Health: 438 HP.
- Mana: 1095.
- Attack Damage: 105.5.
- Defense Power: 105.5.
- Work Efficiency: 249.25%.

Tambahkan perkembangan mana regeneration, movement speed, cooldown reduction, combat accuracy, dan self-recovery secara terkontrol.

Defense Power merupakan statistik custom dengan diminishing returns, bukan vanilla Armor Attribute.

Work Efficiency meningkatkan kecepatan pekerjaan, bukan menggandakan hasil resource secara otomatis.

Gunakan atribut Minecraft yang kompatibel serta batas aman untuk mencegah damage immunity, movement speed berlebihan, dan ketidakseimbangan AI.

Level up menampilkan animasi, suara, aura, partikel, notifikasi, dan perubahan statistik.

## 10. Milestone Special Effects

Setiap 10 level membuka satu kemampuan permanen.

| Level | Kemampuan |
|---|---|
| 10 | Natural Blessing — regenerasi HP player |
| 20 | Royal Strength — bonus attack damage player |
| 30 | Swift Journey — bonus movement speed |
| 40 | Miner's Blessing — bonus mining speed |
| 50 | Guardian Aura — damage reduction |
| 60 | Nature's Gift — mengurangi exhaustion tertentu |
| 70 | Astral Vision — night vision situasional |
| 80 | Flame Protection — perlindungan api |
| 90 | Royal Fortune — bonus loot terbatas |
| 100 | Soul Protection — perlindungan ketika HP kritis |
| 110 | Ocean Blessing — water breathing |
| 120 | Cleansing Light — menghilangkan debuff tertentu |
| 130 | Wind Guardian — fall damage reduction |
| 140 | Battle Resonance — combat buff |
| 150 | Divine Recovery — regenerasi HP dan mana |
| 160 | Expedition Master — efisiensi pekerjaan |
| 170 | Celestial Barrier — perisai magis |
| 180 | Eternal Protection — perlindungan serangan fatal |
| 190 | Monarch's Presence — aura tempur |
| 200 | Eternal Awakening — ultimate transformation |

Kemampuan terdiri dari passive aura, situational effect, automatic trigger, dan active skill.

Ketentuan:

- Mana cost dan cooldown.
- Jangkauan aura configurable.
- Efek untuk pemilik secara default.
- Tidak menumpuk tanpa batas dengan buff lain.
- Tidak memberikan player keabadian permanen.
- Tidak mengaktifkan aura jarak dekat ketika pendamping sedang berekspedisi jauh.
- Kemampuan perlindungan fatal memiliki cooldown panjang yang persisten.
- Special effect tertentu dapat dinonaktifkan melalui GUI.

Setiap milestone memiliki efek suara, visual, dialog, dan advancement khusus.

## 11. Royal Rank Evolution

Perubahan gelar dan aura berdasarkan level:

- Level 1–19: Royal Companion.
- Level 20–49: Soul Knight.
- Level 50–99: Royal Guardian.
- Level 100–149: Celestial Guardian.
- Level 150–199: Divine Monarch.
- Level 200: Eternal Sovereign.

Setiap perubahan rank membuka peningkatan visual pada aura, mahkota, efek senjata, jubah, animasi, dan dialog.

Player dapat mempertahankan skin asli apabila tidak menginginkan perubahan outfit.

## 12. Magic & Combat System

Pendamping memiliki kemampuan dasar dan skill magis yang terbuka sesuai level:

- Royal Slash.
- Celestial Shield.
- Healing Blessing.
- Astral Step.
- Soul Barrier.
- Light Judgment.
- Eternal Awakening.

Afinitas elemen random:

- Light.
- Fire.
- Ice.
- Lightning.
- Nature.
- Void.

Elemen memengaruhi jenis sihir, warna aura, partikel, efek suara, dan kemampuan khusus.

Combat AI mampu menentukan ancaman, memilih senjata, mengatur jarak, menggunakan shield, menghindar, menyerang, menyembuhkan diri, serta mundur ketika diperlukan.

Jangan menyerang mob pasif, villager, pet, atau player lain secara sembarangan.

Friendly fire dan terrain destruction dinonaktifkan secara default.

## 13. Autonomous Resource Gathering

Pendamping dapat mencari dan mengumpulkan resource secara mandiri tanpa player harus mendampinginya.

Resource yang didukung:

- Seluruh jenis kayu vanilla yang relevan.
- Stone dan Cobblestone.
- Coal, Copper, Iron, Gold.
- Redstone, Lapis Lazuli.
- Diamond dan Emerald.
- Ancient Debris.
- Sand, Gravel, Clay.
- Obsidian.
- Tanaman dan hasil pertanian.
- Resource mod lain melalui tag atau konfigurasi kompatibilitas.

Pendamping benar-benar berjalan, mencari, menambang, menebang, memanen, dan mengambil hasil dari dunia.

Tidak boleh menghasilkan resource secara instan, menggunakan X-Ray, creative inventory tersembunyi, atau duplikasi.

## 14. Sample-Based Assignment

Player wajib memberikan contoh item asli sebelum membuka kemampuan mencari jenis resource tersebut.

Contoh:

- Oak Log → mencari kayu oak.
- Cobblestone → menambang batu.
- Raw Iron → mencari bijih besi.
- Diamond → mencari berlian.
- Ancient Debris → mencari Ancient Debris.

Item harus benar-benar dimiliki player dan divalidasi server.

Contoh item tidak dikonsumsi dan dikembalikan setelah proses pembelajaran.

Jenis resource yang telah dipelajari tersimpan permanen dalam Resource Knowledge Journal.

Pengetahuan mencakup:

- Resource identifier.
- Blok sumber.
- Biome dan dimensi yang sesuai.
- Kedalaman pencarian.
- Peralatan yang diperlukan.
- Lokasi yang pernah dieksplorasi.
- Tingkat risiko.
- Riwayat penugasan.

Jangan memberikan akses otomatis ke resource baru hanya karena level pendamping tinggi.

Player tetap harus memperoleh contoh resource pertama, baik melalui eksplorasi maupun mekanisme survival vanilla yang sah.

Resource langka dapat memiliki persyaratan tambahan berupa level pendamping, equipment, dan izin eksplorasi.

## 15. Royal Expedition System

GUI penugasan menyediakan:

- Slot contoh item.
- Resource yang telah dipelajari.
- Target jumlah.
- Radius pencarian.
- Inventory dan equipment.
- Tingkat risiko.
- Estimasi durasi yang bersifat perkiraan.
- Progress dan lokasi terakhir.
- Perkiraan EXP penugasan.

Mode:

- Gather Until Target.
- Gather Until Inventory Full.
- Gather Until Sunset.
- Gather and Return.
- Cancel Mission.
- Emergency Recall.

Alur pekerjaan:

VALIDATE → PREPARE → EXPLORE → LOCATE → NAVIGATE → GATHER → DEFEND/RECOVER → RETURN → DELIVER.

Pendamping dapat melakukan beberapa ekspedisi secara berurutan melalui mission queue, tetapi hanya satu tugas utama aktif pada satu waktu.

Selesaikan atau jeda tugas ketika target tercapai, inventory penuh, peralatan tidak layak, area tidak tersedia, batas pencarian tercapai, atau kondisi terlalu berbahaya.

## 16. Survival Work Intelligence

Woodcutting AI:

- Mencari pohon sesuai jenis.
- Menebang pohon secara bertahap.
- Mengambil hasil dan sapling.
- Menanam kembali pohon jika diizinkan.
- Menghindari kayu bagian bangunan player.

Mining AI:

- Menjelajahi gua.
- Mencari ore yang terekspos.
- Membuat terowongan terencana jika diizinkan.
- Memasang torch dari inventory.
- Mengingat jalur pulang.
- Menghindari lava dan jurang.
- Menambang sesuai aturan harvest level.

Farming AI:

- Memanen tanaman matang.
- Menanam ulang jika memiliki benih.
- Mengambil hasil panen.
- Menghindari penghancuran tanaman belum matang.

Tool requirements:

- Axe.
- Pickaxe.
- Shovel.
- Hoe.
- Sword.
- Shield.
- Armor.
- Torch.

Gunakan durability, enchantment, mining speed, loot table, dan aturan equipment vanilla.

Kekuatan magis tidak menggantikan kebutuhan peralatan pertambangan yang sesuai.

Hentikan pekerjaan jika alat tidak memadai atau hampir rusak.

## 17. Self-Defense During Expedition

Saat bertugas, pendamping mampu:

- Menghentikan pekerjaan sementara ketika terancam.
- Mengganti peralatan menjadi senjata.
- Mengaktifkan kemampuan magis.
- Bertarung melawan hostile mobs.
- Menghindari bahaya.
- Mundur ke lokasi aman.
- Memulihkan HP dan mana.
- Masuk Downed State jika menerima damage fatal.
- Melanjutkan pekerjaan setelah pulih.
- Membatalkan ekspedisi apabila kondisi tidak memungkinkan.

Resource yang dikumpulkan tidak hilang ketika pendamping tumbang.

Self-defense tidak membutuhkan pengawasan player.

## 18. Profession Skill Progression

Selain level utama, pendamping memiliki proficiency masing-masing dengan rentang 0–100:

- Mining.
- Woodcutting.
- Farming.
- Combat.
- Exploration.
- Navigation.
- Resource Management.
- Self Preservation.

Proficiency meningkat melalui aktivitas terkait.

Level utama meningkatkan kekuatan keseluruhan, sedangkan proficiency meningkatkan kemampuan khusus.

Pendamping yang sering ditugaskan menambang menjadi lebih efisien menambang daripada pendamping yang lebih sering bertarung.

Peningkatan proficiency memengaruhi keputusan AI, waktu kerja, navigasi, dan penghematan durability yang dibatasi.

Tidak boleh meningkatkan hasil resource secara tidak terkendali.

## 19. Inventory & Resource Delivery

Sediakan inventory pribadi pendamping, equipment slots, dan tampilan resource yang diperoleh.

Kapasitas awal 27 slot dan dapat berkembang hingga 54 slot melalui progression.

Setelah tugas selesai, pendamping dapat:

- Berjalan kembali kepada player.
- Menyerahkan hasil langsung melalui GUI.
- Menyimpan hasil ke peti yang ditentukan.
- Menyimpan sisa barang jika inventory tujuan penuh.
- Melaporkan hasil, durasi, ancaman, dan EXP.

Transfer item harus atomik sejauh mekanisme inventory mendukung, tervalidasi server, dan mencegah duplikasi atau kehilangan.

Jika player tidur, pendamping dapat menyimpan hasil di rumah lalu menjaga area atau beristirahat.

## 20. Personality, Emotion & Persistent Memory

Random personality:

- Royal.
- Protective.
- Cheerful.
- Mysterious.
- Gentle.
- Brave.

Dynamic emotion:

- Happy.
- Calm.
- Worried.
- Sad.
- Angry.
- Curious.
- Exhausted.
- Excited.

Pendamping mengingat nama player, rumah, hadiah, penugasan, pencapaian, dimensi, pengalaman bertarung, dan kejadian penting.

Kepribadian memengaruhi dialog, ekspresi, animasi, dan perilaku idle.

Gunakan sistem dialog offline berbasis konteks, event, template, random variation, cooldown, serta memori.

Integrasi LLM untuk percakapan bebas merupakan fitur opsional, bukan dependency wajib.

## 21. Soul Bond Relationship

Tingkatan hubungan:

Stranger → Acquaintance → Companion → Trusted Friend → Soul Guardian → Eternal Bond.

Hubungan berkembang melalui perjalanan, hadiah, interaksi, pertarungan, penugasan, dan pengalaman bersama.

Soul Bond membuka dialog, animasi, kenangan, serta bonus kemampuan tertentu.

Soul Bond berbeda dari level utama.

Hubungan tidak boleh membuat pendamping meninggalkan player secara permanen atau menjadi hostile.

## 22. Companion Control GUI

Buat antarmuka bertema kerajaan, aksen emas, preview 3D, animasi halus, dan tooltip informatif.

Tab utama:

- Overview.
- Statistics.
- Skills.
- Royal Expedition.
- Resource Journal.
- Inventory.
- Equipment.
- Soul Bond.
- Story.
- Settings.

Tampilkan nama, gender, personality, element, level, EXP, rank, health, mana, statistik, proficiency, emotion, status, lokasi, dan efek aktif.

Mode perintah:

- Follow.
- Stay.
- Guard.
- Assist.
- Passive.
- Defensive.
- Aggressive.
- Relax.
- Expedition.
- Return Home.
- Recall.

Sediakan keybind dan Eternal Covenant Seal untuk akses cepat.

Tambahkan opsi mengaktifkan atau menonaktifkan buff, dialog, efek suara, aura, dan kemampuan otomatis.

## 23. HUD & Remote Monitoring

Sediakan HUD opsional dengan:

- Portrait pendamping.
- Nama dan level.
- Health dan mana bar.
- EXP bar.
- Status pekerjaan.
- Progress ekspedisi.
- Downed recovery timer dan indikator Soul Resonance (lihat bagian 32).
- Indikator skill aktif.
- Jarak dan lokasi terakhir.

HUD dapat dipindahkan, diatur ukurannya, atau disembunyikan.

Saat pendamping berada jauh, informasi diperoleh dari status server aktual, bukan progress palsu.

## 24. Animation, Visual Effects & Sound Design

Buat aset original untuk:

Animations:

Idle, walk, run, jump, swim, sit, sleep, bow, wave, talk, read, attack, block, dodge, cast, mine, chop, harvest, downed, recover, level up, dan ultimate transformation.

Visual effects:

Golden shimmer, magical circle, elemental aura, emissive eyes, teleport, healing, shield, royal weapon trails, summoning portal, milestone awakening, dan animasi surat emas.

Sound effects:

Letter opening, UI interaction, footsteps yang sesuai, summoning, combat, magic, mining, woodcutting, healing, teleportation, downed, recovery, level up, rank evolution, expedition completion, dan ultimate.

Tambahkan musik fantasi original untuk ritual dan momen cerita penting.

Sediakan variasi vokal nonverbal laki-laki dan perempuan.

Gunakan audio OGG Vorbis sesuai pipeline produksi, integrasi, dan verifikasi pada bagian 33.

Gunakan GeckoLib hanya jika kompatibilitas versi telah diverifikasi, atau sistem animasi custom yang sesuai.

Tidak mewajibkan shader.

## 25. Story Progression

Chapter I — The Golden Letter.

Chapter II — Forgotten Memories.

Chapter III — The Fallen Kingdom.

Chapter IV — Fragments of Eternity.

Chapter V — Rise of the Monarch.

Chapter VI — The Eternal Covenant.

Cerita terbuka melalui level, Soul Bond, eksplorasi, dan pencapaian tertentu.

Pada level 200, pendamping memperoleh kembali sebagian besar kekuatan Aetherion dan membuka Eternal Awakening.

Tambahkan dialog emosional, kenangan, advancement, dan kejadian naratif.

Cerita tidak boleh menghambat gameplay vanilla atau memaksa player menjalankan quest.

## 26. Multiplayer, Persistence & Networking

Gunakan sistem server-authoritative.

Simpan data identitas dan progres secara persisten:

- Owner UUID dan Companion UUID.
- Gender, nama, appearance seed.
- Personality, emotion, element.
- Level, EXP, rank, proficiency.
- HP, mana, skill unlocks, cooldowns.
- Inventory dan equipment.
- Soul Bond dan story progression.
- Resource Knowledge Journal.
- Mission queue dan progress.
- Home position dan dimension.
- Downed state, recovery timer, dan identifier siklus Downed untuk Soul Resonance.
- Behavior configuration.

Gunakan mekanisme penyimpanan dan sinkronisasi NeoForge yang kompatibel dengan versi target.

Tangani player death, logout, respawn, world restart, dimension travel, entity unload, dan server restart.

Cegah entity duplication, EXP duplication, item duplication, unauthorized commands, serta client packet manipulation.

Client tidak menentukan hasil resource, damage, EXP, maupun keberhasilan penugasan.

## 27. Chunk Management & World Protection

Pendamping harus bisa bertugas jauh dari player melalui chunk loading terbatas.

- Batasi jumlah chunk aktif per pendamping.
- Batasi radius ekspedisi.
- Batasi biaya pencarian pathfinding per tick.
- Lepaskan chunk ticket setelah selesai.
- Jeda tugas ketika batas server tercapai.
- Jangan menyimulasikan hasil resource yang tidak benar-benar dikumpulkan.
- Simpan progres secara konsisten.
- Penugasan dijeda ketika pemilik offline secara default.

Sediakan protected home radius, blacklist, whitelist, mining permission, tree cutting permission, dan dimension permission.

Hormati spawn protection, sistem claim yang didukung, dan event perlindungan blok.

Jika keamanan blok atau kepemilikan area tidak dapat dipastikan, hindari penghancuran blok tersebut secara default.

## 28. Configuration & Performance

Seluruh mekanisme penting harus configurable:

- Max level dan EXP curve.
- Base stats dan stat growth.
- Skill strength, range, mana, cooldown.
- EXP rewards dan anti-exploit.
- Companion recovery.
- Gathering speed.
- Proficiency growth.
- Inventory capacity.
- Expedition radius dan chunk budget.
- AI update frequency.
- Mining permission.
- World protection.
- Friendly fire.
- Story frequency.
- Dialogue frequency.
- Particle density.
- Sound volume.
- Difficulty presets.

Sediakan preset Balanced, Casual, dan Overpowered.

Balanced menjadi preset default.

Optimalkan penggunaan CPU, memory, entity ticking, pathfinding, networking, rendering, dan particle spawning.

## 29. Architecture & Development Phases

Pisahkan modul:

Core, Registry, Entity, AI, Navigation, Combat, Magic, Progression, Profession, Expedition, Resource Knowledge, Inventory, GUI, HUD, Network, Persistence, Story, Soul Resonance, Animation, Rendering, Audio, Particles, Config, dan Localization.

Tahapan implementasi:

1. Foundation: project, registry, entity, Golden Letter, gender selection.
2. Companion Core: skin, navigation, follow, immortality, persistence, dan fondasi state/event Soul Resonance.
3. Progression: EXP, level 200, statistics, ranks, milestones.
4. Expedition: sample-based assignment, woodcutting, mining, farming, resource delivery.
5. Combat: self-defense, elemental magic, player protection.
6. Personality: memory, emotion, Soul Bond, dialogue, story.
7. Presentation: GUI, HUD, animation, texture, particles, sounds, produksi aset audio original (bagian 33), dan efek client Soul Resonance.
8. Validation: multiplayer, restart recovery, protection, exploit prevention, Soul Resonance, validasi aset dan playback audio (bagian 33), optimization, compatibility, quality gates, final clean build, dan pengujian JAR distribusi (bagian 34).

Setiap fase harus menghasilkan modul yang dapat diuji sebelum melanjutkan integrasi. Jalankan build dan test terkait serta catat hasil aktual sesuai quality gate pada bagian 34.

## 30. Deliverables & Acceptance Criteria

Hasil akhir:

- Complete Java source code.
- Gradle project dan wrapper.
- Registry dan configuration files.
- Original character models dan skins.
- Animated item textures.
- GUI dan HUD.
- Animations dan particle assets.
- Sound effects, variasi vokal, musik original, dan ambient loops OGG Vorbis yang telah diverifikasi.
- `sounds.json`, SoundEvent registry, manifest aset audio, serta script/source procedural synthesis jika digunakan.
- Localization.
- Tags, loot tables, advancements, dan data generation.
- `README.md`, installation guide, dan gameplay guide.
- Technical documentation dan daftar dependency.
- `CHANGELOG.md`, `TEST_REPORT.md`, dan `KNOWN_ISSUES.md`.
- Complete Source ZIP.
- Compiled Mod JAR distribusi setelah final clean build berhasil, dapat dipasang melalui folder `mods` sesuai requirement yang terdokumentasi; status kelayakan mengikuti hasil test bagian 34.
- `SHA256SUMS.txt` untuk JAR distribusi final.

Kriteria penerimaan wajib:

- Player baru memperoleh surat emas tepat satu kali.
- Gender, skin, dan pendamping tersimpan setelah restart.
- Pendamping mengikuti, bertarung, dan bertahan tanpa mati permanen.
- Pendamping dapat bekerja mandiri berdasarkan contoh resource.
- Resource benar-benar diambil dari dunia.
- Peralatan mengikuti aturan survival.
- EXP diperoleh dari pekerjaan nyata.
- Level berkembang hingga 200.
- Seluruh 20 milestone dapat terbuka dan bekerja sesuai persyaratan.
- Pendamping dapat mempertahankan diri selama ekspedisi.
- Inventory dan hasil pekerjaan aman.
- Multiplayer tidak menyebabkan duplikasi atau kepemilikan silang.
- Mod tidak merusak bangunan atau area terlindungi.
- Dedicated server tidak memuat client-only classes.
- Seluruh acceptance criteria Soul Resonance pada bagian 32 terpenuhi.
- Seluruh acceptance criteria Original Audio & Asset Generation pada bagian 33 terpenuhi.
- Seluruh quality gate wajib pada bagian 34 lulus sebelum mod dinyatakan production-ready; JAR distribusi diuji pada instance client dan dedicated server, serta checksum dan laporan pengujian disediakan.

Jangan menggunakan pseudocode atau placeholder untuk fitur yang dinyatakan selesai.

Jangan mengklaim build, runtime test, aset, atau fitur berhasil jika belum benar-benar dibuat dan diverifikasi.

Jika terdapat keterbatasan teknis, dokumentasikan secara transparan dan gunakan alternatif kompatibel.

## 31. Final Design Principle

Eternal Friends AI harus menghadirkan seorang teman yang tumbuh bersama player.

Pada awal permainan, ia merupakan bangsawan yang kehilangan sebagian besar kekuatannya.

Melalui pengalaman, pekerjaan, pertarungan, eksplorasi, dan hubungan dengan player, ia berkembang menjadi penjaga kerajaan abadi yang sangat kuat.

Player tetap menemukan resource pertama, menentukan tujuan, menyediakan peralatan, dan menjalani petualangannya sendiri.

Pendamping membantu pekerjaan berulang, menjaga keselamatan, dan memperkaya pengalaman survival tanpa menghilangkan makna perjuangan player.

## 32. Soul Resonance & Shared Soul Connection

Player dan pendamping memiliki hubungan spiritual permanen melalui Eternal Covenant. Ikatan ini memungkinkan player merasakan kondisi pendamping meskipun terpisah oleh jarak atau dimensi.

### Soul Damage Pulse

- Setiap damage valid yang benar-benar mengurangi HP pendamping memicu denyutan cahaya biru transparan di tepi layar pemilik, dengan animasi expanding and fading pulse.
- Intensitas mengikuti rasio HP yang hilang terhadap maksimum HP pendamping, dengan batas intensitas aman. Damage ringan menghasilkan denyutan kecil; damage berat menghasilkan denyutan lebih kuat.
- Putar efek suara detak jantung magis yang lembut. Gabungkan damage yang berdekatan dan gunakan cooldown visual serta audio untuk mencegah spam dan flashing.
- Jangan memberikan damage langsung kepada player. Damage yang ditolak, dibatalkan, atau tidak mengurangi HP tidak memicu pulse.

### Soul Distress

- HP di bawah 50%: detak jantung spiritual sesekali.
- HP di bawah 25%: denyutan biru dan indikator peringatan.
- HP di bawah 10%: peringatan kondisi jiwa kritis.
- Hanya gunakan tingkat distress tertinggi yang sedang berlaku. Berikan cooldown pada dialog dan notifikasi, serta hysteresis yang dapat dikonfigurasi untuk menghindari pergantian indikator berulang di sekitar ambang HP.
- Efek berhenti ketika HP melewati ambang pemulihan terkait. Downed State menggantikan distress normal.

### Soul Collapse

- Ketika pendamping berpindah dari kondisi aktif ke Downed State, tampilkan denyutan energi biru kuat pada layar pemilik.
- Berikan efek vanilla Darkness selama 100 game ticks (5 detik pada 20 TPS) secara default kepada pemilik yang sedang online. Durasi dapat dikonfigurasi server; nilai 0 menonaktifkan Darkness.
- Putar detak jantung berat dan suara retakan kristal spiritual, tampilkan notifikasi kondisi pendamping dan recovery timer aktual melalui HUD.
- Jangan memberikan damage, mengurangi maksimum HP, atau membunuh player.
- Efek dipicu tepat satu kali untuk setiap transisi aktif → Downed. Damage tambahan, entity reload, login ulang, dan sinkronisasi status tidak boleh memicu ulang collapse.
- Jangan menimpa atau menghapus efek Darkness lain yang lebih kuat atau berdurasi lebih panjang secara paksa.

### Soul Recovery

- Selama pemulihan, tampilkan indikator regenerasi jiwa, denyutan biru lembut dengan interval terbatas, serta progres pemulihan berdasarkan data server sebenarnya.
- Recovery timer mengikuti Immortality & Downed System pada bagian 7, bukan timer terpisah. Jika simulasi pendamping dijeda, timer HUD juga harus mengikuti status aktual.
- Ketika pendamping selesai memulihkan diri dan bangun, tampilkan denyutan biru keemasan, suara pemulihan spiritual, dan notifikasi bahwa pendamping telah kembali sadar.
- Kembalikan ikatan jiwa menjadi normal. Event pemulihan hanya terjadi sekali per siklus Downed.

### Soul Resonance Dialogue

- Damage berat: “Aku masih bisa bertahan. Jangan khawatirkan aku.”
- HP kritis: “Ikatan jiwa kita mulai melemah... Aku harus mencari tempat aman.”
- Downed State: “Maaf... kekuatanku belum cukup...”
- Recovery: “Aku bisa merasakan jiwamu. Berikan aku sedikit waktu.”
- Recovered: “Ikatan kita kembali pulih. Aku siap melanjutkan perjalanan.”

Dialog mengikuti sistem localization, personality, event priority, dan cooldown. Status Downed memiliki prioritas atas dialog damage dan distress.

### Technical Requirements

- Gunakan server-authoritative damage and state detection serta networking yang kompatibel dengan NeoForge 1.21.1. Verifikasi API sebelum implementasi.
- Pisahkan snapshot status persisten dari event visual/audio sekali pakai. Snapshot tidak boleh memainkan kembali event lama.
- Validasi Owner UUID dan Companion UUID; kirim event hanya kepada pemilik yang terikat, termasuk lintas dimensi selama event pendamping terdeteksi server.
- Tidak diperlukan chunk loading tambahan hanya untuk efek resonansi. Jika entity tidak aktif, tampilkan status terakhir atau paused, bukan informasi yang dibuat-buat.
- Gunakan custom client-side HUD overlay, animasi berbasis waktu client, dan original OGG heartbeat serta spiritual sound effects. Jangan memuat client-only classes pada dedicated server.
- Simpan Downed State, progres recovery, dan identifier siklus Downed secara persisten. Gunakan identifier event/cycle dan rate limiting untuk mencegah packet spam, efek ganda, serta pengulangan akibat reload.
- Jika pemilik offline, simpan status pendamping tetapi jangan mengantrekan damage pulse atau Darkness lama untuk diputar saat login. Saat login atau respawn, sinkronkan kondisi aktual.
- Mendukung singleplayer, LAN, dan multiplayer tanpa efek silang antarpemilik.

### Accessibility & Configuration

Sediakan pengaturan Soul Pulse Intensity, Heartbeat Volume, Critical Health Warning, Soul Recovery Notification, Reduced Motion Mode, serta opsi menonaktifkan efek visual dan audio. Soul Collapse Duration default 5 detik (100 ticks), dikendalikan server.

Reduced Motion menggantikan animasi ekspansi dengan indikator lembut atau statis. Sediakan pilihan menonaktifkan Darkness melalui pengaturan server yang sesuai; menonaktifkan overlay tidak otomatis menonaktifkan status effect vanilla. Hindari efek stroboskopik, kedipan cepat, dan perubahan kamera berlebihan.

### Lore Integration

Ikatan Eternal Covenant menyatukan resonansi dua jiwa tanpa menyatukan tubuh fisik mereka. Ketika pendamping terluka, gema spiritual mencapai player dalam bentuk denyutan biru. Ketika tubuh pendamping kehilangan kesadaran, gangguan ikatan menyebabkan kegelapan sementara pada penglihatan player. Namun, jiwa pendamping tidak pernah benar-benar terputus. Selama Eternal Covenant masih ada, pendamping akan selalu kembali.

### Acceptance Criteria — Soul Resonance

- Damage ringan dan berat menghasilkan intensitas pulse berbeda, tanpa mengurangi HP player.
- Ambang HP 50%, 25%, dan 10% menghasilkan indikator yang sesuai tanpa spam.
- Serangan fatal memicu satu Soul Collapse dan Darkness default 100 ticks; tidak berulang selama siklus Downed yang sama.
- HUD menunjukkan recovery yang aktual; setelah pulih, event recovered hanya muncul sekali. Siklus Downed berikutnya dapat memicu collapse baru.
- Pemilik menerima event lintas dimensi; player lain tidak menerima event maupun Darkness tersebut.
- Logout, respawn, entity unload, dan server restart tidak menggandakan event atau menghilangkan status recovery persisten.
- Konfigurasi visual/audio, Reduced Motion, dan durasi Darkness bekerja sesuai pengaturan.
- Uji singleplayer dan dedicated multiplayer, termasuk serangan beruntun, damage yang dibatalkan, pemilik offline, dan efek Darkness dari sumber lain.

## 33. Original Audio & Asset Generation

Bertindak juga sebagai Professional Game Sound Designer dan Audio Engineer. Gunakan seluruh kemampuan audio generation dan procedural audio synthesis yang tersedia untuk menghasilkan aset suara original Eternal Friends AI. Audio merupakan bagian fungsional mod, bukan sekadar dekorasi atau daftar nama file.

### Audio Production & Creative Direction

- Buat file audio nyata, bukan sekadar nama file atau placeholder.
- Buat sound effect fantasi kerajaan, sihir, pertarungan, penyembuhan, teleportasi, dan resonansi jiwa; lengkapi seluruh kebutuhan suara pada bagian 24 dan 32.
- Buat variasi suara karakter laki-laki dan perempuan, termasuk vokal nonverbal untuk salam, reaksi damage, kelelahan, casting, downed, dan recovery. Jangan meniru suara orang nyata tanpa izin.
- Buat musik instrumental original bertema Aetherion, dengan identitas melodi kerajaan, misteri, dan ikatan jiwa. Sediakan musik ritual pemanggilan, ambient, dan momen cerita penting.
- Sediakan minimal tiga variasi berbeda untuk setiap kelompok suara yang sering diputar agar tidak monoton; pilih variasi secara acak tanpa mengulang secara berlebihan.
- Gunakan aset original dan dokumentasikan metode pembuatan serta lisensi dependency yang digunakan. Jangan mengambil musik atau efek suara berhak cipta tanpa izin.

### Audio Format & Mixing

- Gunakan format OGG Vorbis yang kompatibel dengan Minecraft 1.21.1; ekstensi `.ogg` saja tidak cukup untuk membuktikan codec yang benar.
- Gunakan mono untuk positional sound dan stereo untuk musik atau efek layar non-positional.
- Normalisasi volume secara konsisten antarkelompok suara, pertahankan dinamika yang wajar, dan hindari clipping. Gunakan headroom yang aman (rekomendasi peak maksimum -1 dBFS sebelum encoding) dan periksa kembali hasil decode.
- Gunakan seamless looping untuk ambient music. Periksa sambungan akhir-awal agar tidak muncul klik, jeda, atau lonjakan volume yang mengganggu.
- Gunakan envelope, fade, dan variasi pitch/volume yang terbatas untuk menghindari suara tajam atau melelahkan.

### Minecraft Integration

- Simpan aset pada `src/main/resources/assets/eternalfriends/sounds/` dengan nama file lowercase dan struktur folder yang konsisten.
- Buat `src/main/resources/assets/eternalfriends/sounds.json`, SoundEvent registry, dan integrasi audio dengan seluruh mekanisme mod. Verifikasi API registry dan playback sesuai NeoForge 1.21.1 sebelum implementasi.
- Kelompokkan sound event berdasarkan UI, covenant, character, combat, magic, work, progression, soul, dan music; gunakan event yang sama untuk kelompok variasi suara yang relevan.
- Sinkronkan audio dengan animasi, damage, spell casting, level up, milestone, downed state, dan soul recovery.
- Bedakan positional world sound dari suara HUD atau spiritual yang hanya boleh diterima pemilik pendamping, termasuk lintas dimensi sesuai bagian 32. Hindari pemutaran ganda antara server dan client.
- Terapkan cooldown, batas suara simultan, prioritas event, serta pengaturan volume dan mute. Soul Collapse mengungguli pulse damage biasa; efek recovery dan collapse tidak dimainkan ulang akibat snapshot, relog, atau reload entity.
- Gunakan streaming untuk musik berdurasi panjang bila sesuai. Pastikan ambient loop berhenti atau bertransisi dengan benar ketika konteks berubah.
- Pastikan seluruh audio dapat dimainkan secara offline tanpa API eksternal, termasuk pada dedicated server dengan client yang memasang mod. Jangan memuat kelas audio client-only pada server.

### Procedural Synthesis Fallback

- Jika audio generation tidak tersedia, gunakan procedural synthesis melalui Python sebagai alternatif. Gunakan oscillator, noise, envelope, filter, harmonik, reverb, dan komposisi melodi original sesuai kebutuhan; ekspor atau encode ke OGG Vorbis dengan encoder yang tersedia.
- Buat script yang dapat dijalankan ulang dengan seed dan dependency yang terdokumentasi. Gunakan variasi parameter terkontrol untuk menghasilkan minimal tiga varian yang benar-benar berbeda pada suara berulang.
- Untuk vokal karakter, gunakan audio generation original jika tersedia; bila hanya mampu menghasilkan vokal nonverbal bergaya sintetis, jelaskan keterbatasannya dan jangan menyatakannya sebagai voice acting manusia yang realistis.
- Jangan mengganti audio yang belum dibuat dengan file kosong, silence, atau placeholder. Jika encoder atau kemampuan yang diperlukan tidak tersedia, laporkan aset yang belum selesai secara eksplisit.

### Verification & Acceptance Criteria — Original Audio

- Verifikasi keberadaan, codec OGG Vorbis, durasi positif, channel count, keterbacaan/decode, level volume, dan tidak adanya clipping pada setiap file audio.
- Verifikasi minimal tiga variasi nyata untuk setiap sound event yang sering diputar dan uji sambungan loop ambient.
- Pastikan seluruh path pada `sounds.json` merujuk ke file nyata, setiap SoundEvent yang digunakan terdaftar, dan seluruh file yang diperlukan disertakan dalam build JAR.
- Uji fungsi playback di Minecraft: UI, summoning, karakter, pekerjaan, combat, healing, teleportasi, level up, milestone, Soul Damage Pulse, Soul Collapse, dan Soul Recovery.
- Uji audio pada singleplayer dan dedicated multiplayer, termasuk pemilik lintas dimensi, player lain, pengaturan mute, cooldown, dan pencegahan playback ganda.
- Buat manifest aset audio yang mencatat event ID, path, variasi, durasi, codec, channel, metode pembuatan, dan status verifikasi. Bedakan verifikasi file/decode dari pengujian playback runtime.
- Jangan mengklaim aset audio telah selesai apabila file sebenarnya belum dihasilkan atau diverifikasi. Jangan mengklaim playback dalam game berhasil jika runtime test belum dilakukan.

## 34. Strict Quality Assurance, Testing & Release

Bertindak juga sebagai Senior QA Engineer dan Minecraft Mod Compatibility Engineer. Terapkan Safety First, Test-Driven Development (TDD), Incremental Development, dan Quality Gate Validation. Target akhir adalah mod JAR distribusi yang benar-benar dapat dipasang dan dimainkan pada Minecraft Java 1.21.1 dengan NeoForge 21.1.x dan Java 21, bukan sekadar source code, project Gradle, atau JAR development.

### 34.1 API Compatibility & Incremental Development

- Verifikasi class, method, signature, event, registry, mappings, dependency, dan konfigurasi build terhadap dokumentasi serta source API versi target. Jangan menebak API atau mengambil contoh dari versi/loader lain tanpa validasi.
- Gunakan Gradle Wrapper yang kompatibel, pin versi Minecraft, NeoForge, plugin build, dan dependency; dokumentasikan versi yang benar-benar digunakan.
- Buat test untuk perilaku inti sebelum atau bersamaan dengan implementasi. Jalankan build dan test setelah setiap modul utama selesai; jangan menumpuk seluruh fitur tanpa validasi bertahap.
- Jalankan unit test, integration test, Minecraft GameTest, runtime test, dan regression test sesuai dukungan lingkungan. Gunakan world pengujian terpisah atau salinan world yang memiliki izin, bukan world survival utama player.
- Analisis crash report, stack trace, dan `latest.log` apabila terjadi masalah. Perbaiki akar masalah, jangan menyembunyikan exception, menonaktifkan test, atau menghapus fitur diam-diam hanya agar build berhasil.
- Jalankan kembali test terkait dan regression test setelah perbaikan. Periksa null pointer, race condition, thread safety, memory leak, packet spam, entity duplication, dan pengelolaan chunk ticket.
- Jangan menggunakan pseudocode, stub, aset kosong, atau placeholder untuk fitur yang diklaim selesai. Fitur yang belum selesai harus dicatat secara eksplisit.

### 34.2 Mandatory Test Matrix

- Foundation: surat diberikan tepat satu kali, pemilihan gender dan skin, summon, validasi owner UUID, recall, serta pencegahan duplikasi.
- Companion lifecycle: player death/respawn, fatal damage, Downed State, recovery, void, entity removal, logout/login, chunk unload/reload, dimension travel, save/load, world dan server restart.
- Progression: uji seluruh level 1–200 dengan test terparameterisasi bila memungkinkan, formula EXP/stat, batas maksimum, multi-level-up, penyimpanan, serta seluruh 20 milestone, cooldown, mana, aura, dan perlindungan fatal.
- Expedition: validasi contoh item, tool tier, durability, pencarian resource nyata, inventory penuh, pembatalan, self-defense, recovery, delivery, protected area, chunk budget, dan pencegahan exploit EXP/item.
- Multiplayer: singleplayer, LAN, dedicated server, minimal dua pemilik berbeda, otorisasi packet, isolasi efek Soul Resonance, perpindahan dimensi, disconnect/reconnect, dan concurrent inventory operations. Pastikan dedicated server tidak memuat client-only classes.
- Soul Resonance: damage valid/batal, ambang HP, Darkness satu kali per siklus Downed, recovery timer aktual, efek lintas dimensi, konfigurasi aksesibilitas, dan pencegahan spam/replay.
- Assets: validasi texture, model, animation, particle, sound OGG Vorbis, localization, resource JSON, metadata, registry ID, dan referensi resource. Pastikan tidak ada missing texture, missing sound, atau dependency wajib yang tidak terdokumentasi; uji tampilan dan playback aktual saat runtime memungkinkan.
- Performance & safety: uji kondisi normal, batas, dan skenario ekstrem yang representatif; periksa server tick, pathfinding, chunk loading, entity count, packet rate, dan resource cleanup. Semua manipulasi dunia dan inventory harus tervalidasi server, dijalankan pada thread yang tepat, serta menghormati proteksi dunia.
- Gameplay: uji survival dari awal, penugasan berbasis contoh resource, balancing, perkembangan pendamping, dan integrasi fitur tanpa merusak progres vanilla. Bedakan test otomatis dari playtest manual.

### 34.3 Quality Gates & Evidence

Gunakan status berikut pada setiap test case:

| Status | Arti |
|---|---|
| PASS | Test benar-benar dijalankan dan hasil memenuhi expected result. |
| FAIL | Test dijalankan tetapi hasil tidak sesuai. |
| NOT TESTED | Test belum dijalankan. |
| BLOCKED | Test tidak dapat dijalankan karena kendala yang dijelaskan. |

Catat ID test, versi build, lingkungan, langkah reproduksi, expected result, actual result, status, dan bukti berupa log atau output test yang tersedia. Jangan mengarang bukti atau menganggap test lulus hanya karena kode berhasil dikompilasi.

Pisahkan empat quality gate:

1. **Build Success:** kompilasi, pemrosesan resource, test build yang dijalankan, serta packaging Gradle berhasil.
2. **Runtime Success:** JAR distribusi yang sama berhasil dimuat pada instance client dan dedicated server sesuai target tanpa crash yang menghalangi penggunaan.
3. **Functional Success:** fitur yang dipersyaratkan lulus test fungsional dan regression sesuai cakupan yang dilaporkan.
4. **Gameplay Validation:** playtest survival dan multiplayer membuktikan alur gameplay, balancing, stabilitas, dan pengalaman pendamping sesuai kriteria yang diuji.

Jangan menganggap gate berikutnya lulus hanya karena gate sebelumnya lulus. Jangan menyatakan production-ready jika quality gate wajib belum lulus atau masih ada masalah kritis/tinggi yang menghalangi penggunaan, membahayakan save, atau menyebabkan duplikasi. Jika lingkungan membatasi pengujian, laporkan NOT TESTED/BLOCKED beserta alasannya.

### 34.4 Installable JAR & Release Build

- Jalankan final clean build menggunakan Gradle Wrapper (`./gradlew clean build` pada Linux/macOS atau `gradlew.bat clean build` pada Windows), dengan JDK 21. Gunakan task tambahan hanya bila diperlukan dan telah diverifikasi sesuai konfigurasi project NeoForge yang digunakan.
- Ambil artifact distribusi yang benar dari output build (umumnya `build/libs/`). Jangan menyerahkan sources JAR, JAR development, ZIP source, atau archive yang hanya diganti ekstensi menjadi `.jar` sebagai mod siap dipasang.
- Gunakan nama distribusi yang jelas, misalnya `eternalfriends-<mod-version>-mc1.21.1-neoforge.jar`. Pastikan versi dan metadata konsisten dengan project.
- Inspeksi isi JAR: compiled classes, metadata mod NeoForge yang sesuai, assets, data, localization, konfigurasi/resource yang diperlukan, dan dependency yang dipaketkan secara sah bila memang dibutuhkan. Pastikan tidak ada secrets, API key, file cache, atau artefak development yang tidak diperlukan.
- Pastikan dependency runtime wajib dinyatakan pada metadata yang tepat dan README, dengan versi kompatibel serta tautan resmi. Jangan mewajibkan pengguna menginstal IDE, Gradle, atau menjalankan source code untuk memainkan mod. Jangan menyertakan Minecraft atau NeoForge secara ilegal ke dalam JAR.
- Uji JAR final pada instance Minecraft NeoForge terpisah melalui folder `mods`, bukan hanya `runClient` di IDE. Uji juga JAR yang sama pada dedicated server dan client yang memasangnya. Catat versi persis, dependency, hash JAR yang diuji, log, serta hasil startup dan fitur inti.
- JAR hanya boleh disebut **siap dimainkan / production-ready** sesuai bukti gate yang lulus. Jika build berhasil tetapi runtime atau gameplay belum diuji, sediakan JAR sebagai build uji (alpha/beta atau unverified) dengan peringatan yang jelas; jangan menyatakan kompatibilitas terjamin. Jika build gagal, jangan membuat JAR palsu atau menyajikan artifact lama sebagai build terbaru.
- Hitung SHA-256 dari byte file JAR distribusi final setelah seluruh proses packaging selesai. Verifikasi checksum dan jangan mengubah JAR setelah checksum dibuat tanpa menghitung ulang serta mengulang validasi yang relevan.
- Sediakan file JAR sebagai artifact unduhan langsung apabila lingkungan memungkinkan, bukan hanya potongan kode, nama file, atau instruksi kompilasi. Sediakan Source ZIP terpisah agar project tetap dapat dikembangkan.

### 34.5 Final Release Deliverables & Installation

Lengkapi deliverables bagian 30 dengan:

- Compiled Mod JAR distribusi (jika build benar-benar berhasil).
- Complete Source ZIP, termasuk Gradle Wrapper, source, resource, test, dan script generasi aset yang diperlukan untuk membangun ulang mod.
- `README.md`: versi target, requirement Java/loader, dependency wajib/opsional, cara instalasi, konfigurasi, gameplay guide, dan cara build ulang.
- `CHANGELOG.md`: perubahan fitur, perbaikan, perubahan kompatibilitas, dan versi release.
- `TEST_REPORT.md`: test matrix, status PASS/FAIL/NOT TESTED/BLOCKED, bukti, dan hasil masing-masing quality gate.
- `KNOWN_ISSUES.md`: bug, fitur belum selesai, keterbatasan pengujian, dampak, dan workaround yang telah diketahui.
- Daftar dependency dan lisensi yang relevan.
- Panduan instalasi client/dedicated server, backup save, update, serta cara melaporkan bug dengan `latest.log` dan crash report yang relevan.
- `SHA256SUMS.txt`: checksum SHA-256 JAR distribusi yang sebenarnya.

Panduan instalasi pemain: gunakan profil Minecraft Java 1.21.1 dengan NeoForge 21.1.x yang kompatibel dan Java 21, pasang JAR distribusi beserta dependency wajib ke folder `mods` pada instance yang sesuai, lalu jalankan game. Untuk multiplayer, pasang mod/dependency yang diperlukan pada client dan server yang kompatibel. Uji dahulu pada world baru atau salinan backup sebelum menggunakan world survival utama.

Apabila lingkungan tidak dapat menjalankan Gradle, Minecraft client, dedicated server, atau alat pengujian tertentu, dokumentasikan keterbatasan secara transparan, serahkan artifact yang benar-benar tersedia, dan berikan perintah reproduksi yang tepat. Jangan mengklaim build, runtime, functional success, gameplay validation, atau release production-ready tanpa bukti nyata.

---

Jangan memulai implementasi sebelum pemilik project menyetujui Master Prompt ini.
