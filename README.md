# NusaCore — plugin server ala MineFine

Satu plugin Paper berisi: **Rank VIP/LEGEND**, **Lobby + kompas pemilih mode**, **SkyBlock & AcidIsland**, **SkyWars**, dan **BedWars**.
Pesan di dalam game berbahasa Indonesia.

Ini kode buatan sendiri dengan fitur yang mirip, bukan salinan script MineFine.

## Bisa untuk HP (Bedrock) dan PC (Java)

Plugin ini jalan di server **Paper 1.21.4**. Supaya pemain Minecraft PE/Bedrock (HP, konsol) juga bisa masuk, tambahkan:

- **GeyserMC** (pemain Bedrock bisa join server Java)
- **Floodgate** (pemain Bedrock tidak perlu akun Java)

Semua menu di plugin ini berupa chest GUI, jadi tetap bisa dipakai pemain Bedrock lewat Geyser.

## 1. Build jar

**Cara A — GitHub (tanpa install apa-apa):** upload folder ini ke repo GitHub. Workflow `.github/workflows/build.yml` akan otomatis build.
Buka tab **Actions** → run terbaru → unduh artifact **NusaCore-jar**.

**Cara B — di komputer:** install JDK 21 + Maven, lalu jalankan:
```
mvn package
```
Hasilnya ada di `target/NusaCore.jar`.

## 2. Pasang di server

1. Taruh `NusaCore.jar` (plus Geyser & Floodgate kalau perlu) ke folder `plugins/`.
2. Nyalakan server. World `skyblock` dan `acidisland` dibuat otomatis.
3. Berdiri di lobby, ketik `/setlobby`.

## 3. Perintah

| Perintah | Fungsi |
|---|---|
| `/lobby` (`/hub`, `/spawn`) | kembali ke lobby |
| Kompas di lobby | menu pilih mode |
| `/rank set <pemain> <member\|vip\|legend>` | atur rank (admin) |
| `/fly` | terbang — VIP & LEGEND, hanya di world dalam `fly-worlds` |
| `/feed` | isi lapar — LEGEND |
| `/is create\|home\|sethome\|reset [acid]` | pulau SkyBlock / AcidIsland |
| `/sw join\|leave\|list` | SkyWars |
| `/bw join\|leave\|list` | BedWars |

Rank LEGEND juga punya efek partikel (api di kaki) otomatis.

## 4. Setup arena SkyWars

1. Buat/import map SkyWars sebagai world sendiri (misalnya pakai Multiverse), contoh nama world `sw_map1`. Taruh peti di pulau-pulau.
2. Masuk ke world itu, ketik `/sw create map1`.
3. Berdiri di titik spawn tiap pulau, lalu ketik `/sw addspawn map1`. Kandang kaca akan dibangun di sekeliling titik itu. Ulangi untuk semua pulau (minimal 2).
4. Opsional: `/sw setmin map1 2`.
5. Arena siap. Pemain masuk lewat kompas atau `/sw join`.

Kandang kaca dibuat otomatis, peti diisi acak (atur di `config.yml` → `skywars.chest-loot`).

## 5. Setup arena BedWars

1. Siapkan map BedWars sebagai world sendiri, misalnya `bw_map1`, lengkap dengan kasur tiap tim.
2. `/bw create map1 2` → 2 pemain per tim.
3. `/bw setwait map1` → titik tunggu sebelum mulai.
4. Untuk tiap tim (`red`, `blue`, `green`, `yellow`):
   - berdiri di spawn tim → `/bw setspawn map1 red`
   - arahkan crosshair ke kasur tim → `/bw setbed map1 red`
   - berdiri di generator tim → `/bw setgen map1 red`
5. `/bw adddiamond map1`, `/bw addemerald map1` di generator tengah.
6. `/bw addshop map1` di tempat villager toko.

Aturan: kasur sendiri tidak bisa dihancurkan, hanya blok pasangan pemain yang bisa dihancurkan, mati saat kasur masih ada = respawn 5 detik, kasur hancur = final kill.

## Cara kerja arena

Setiap game memakai **salinan** world template (`nc_<arena>_<nomor>`), lalu salinan itu dihapus setelah game selesai. Map asli tidak pernah rusak.
**Jangan** main di world template. Pakai world template hanya untuk setup.

## Batasan versi awal ini

- Belum ada sistem pembayaran rank. Rank diberikan admin lewat `/rank set`.
- SkyWars solo saja (belum ada tim). BedWars belum punya upgrade tim/trap.
- Belum ada scoreboard samping dan statistik menang/kalah.
- Untuk server besar dengan banyak game paralel, sebaiknya pakai jaringan BungeeCord/Velocity dengan server terpisah per mode.
