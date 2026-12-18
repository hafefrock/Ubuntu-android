<p align="center">
  <img src="docs/ubuntu_mobile_icon.svg" alt="Ikon Ubuntu Mobile" width="128" height="128" />
</p>

<h1 align="center">Ubuntu Mobile</h1>

<p align="center">
  <strong>Desktop Linux ala Windows 11 & Mode Mobile di Android dengan mesin Ubuntu asli (Termux/proot-distro) dan Layar GUI tertanam.</strong>
</p>

**Ubuntu Mobile** adalah aplikasi Android berbasis **Kotlin & Jetpack Compose** dengan tampilan desktop ala **Windows 11 (Mica)** dan mode **Mobile (HP)** yang menjalankan mesin **Ubuntu asli** di belakang layar melalui jembatan **Termux (`proot-distro`)**.

Aplikasi ini juga dilengkapi jendela **Layar GUI Ubuntu** tertanam (noVNC lokal) sehingga desktop grafis XFCE dan aplikasi Linux GUI seperti **Firefox**, **GIMP**, **Thunar**, **Mousepad**, dan **XFCE Terminal** dapat ditampilkan langsung di dalam aplikasi tanpa perlu membuka aplikasi VNC Viewer atau Termux:X11 terpisah.

---

## Daftar Isi

1. [Fitur Utama](#fitur-utama)
2. [Arsitektur & Alur Kerja](#arsitektur--alur-kerja)
3. [Katalog Aplikasi Ubuntu Bawaan](#katalog-aplikasi-ubuntu-bawaan)
4. [Struktur Proyek](#struktur-proyek)
5. [Prasyarat & Konfigurasi Termux](#prasyarat--konfigurasi-termux)
6. [Cara Menggunakan](#cara-menggunakan)
7. [Deep Link & Intent Callback](#deep-link--intent-callback)
8. [Penyimpanan Data](#penyimpanan-data)
9. [Keamanan & Batasan Teknis](#keamanan--batasan-teknis)
10. [Teknologi & Dependensi](#teknologi--dependensi)
11. [Build & Pengujian](#build--pengujian)

---

## Fitur Utama

### 1. Antarmuka Ganda (Desktop Windows 11 & Mobile HP)
- **Desktop (Windows 11 Mica):**
  - Taskbar bawah terpusat dengan tombol **Start 4 kotak**, indikator status mesin Ubuntu di kiri, ikon aplikasi tersemat + indikator aktif di tengah, daftar **aplikasi Ubuntu yang sudah terpasang**, serta system tray (toggle Mobile, Wi-Fi, baterai, jam/tanggal real-time, tombol power) di kanan.
  - **Menu Start** lengkap dengan kolom pencarian (juga bisa langsung menjalankan perintah di Ubuntu), grid **Disematkan**, grid **Aplikasi Ubuntu terpasang**, tombol cepat (**Masuk Ubuntu**, **Update OS**, **Tutup Semua**), serta footer (**Mobile**, **Termux**, **Power**).
  - Jendela floating bergaya Windows 11 (`8.dp` rounded corners, bisa digeser/drag, perkecil/minimize, perbesar/maximize, dan tutup dengan tombol merah `#C42B1C`).
  - Pintasan **Desktop** di sisi kiri (aplikasi sistem) dan sisi kanan (aplikasi Ubuntu terpasang), keduanya dapat digulir pada layar kecil.
- **Mobile (HP):**
  - Orientasi fleksibel (portrait/landscape) dengan jam besar, status Termux & distro aktif, grid aplikasi ramah jempol, baris horizontal **aplikasi Ubuntu terpasang**, dan kolom perintah cepat ke Ubuntu.
  - Tombol satu ketuk untuk berpindah antara mode **Desktop (Windows)** dan **Mobile (HP)**.

### 2. Layar GUI Ubuntu Bawaan (Tanpa Aplikasi VNC Terpisah)
- Menampilkan sesi desktop **XFCE** dan aplikasi grafis Linux langsung di dalam jendela **Layar GUI Ubuntu** menggunakan `WebView` lokal ke `http://127.0.0.1:6080/vnc.html`.
- Pemasangan & penyalaan otomatis komponen GUI (`xfce4`, `xfce4-goodies`, `dbus-x11`, `tigervnc-standalone-server`, `novnc`, `python3-websockify`, `procps`) lewat tombol **Pasang & Jalankan Desktop GUI**.
- Pemantauan koneksi loopback otomatis (polling setiap `2.5` detik saat offline, `8` detik saat aktif) dengan tombol **Muat Ulang**, **Hentikan Server**, **Pasang Ulang**, dan pintasan **Termux**.
- Meluncurkan aplikasi GUI dari toko aplikasi, Taskbar, Desktop, Menu Start, atau Mobile Home akan menjalankan aplikasi di `DISPLAY=:1` dan otomatis membuka/memfokuskan jendela **Layar GUI Ubuntu**.

### 3. Aplikasi Ubuntu (Software Center)
- Kategori terstruktur: **Semua**, **GUI Desktop**, **Terpasang (N)**, **Developer**, **Utilitas**, **Jaringan**, dan **Multimedia**.
- Indikator badge **GUI** (biru) untuk aplikasi grafis dan **Terpasang** (hijau) untuk paket yang sudah berhasil dipasang.
- Tombol **Buka** dan **Hapus** untuk aplikasi terpasang; tombol **Pasang** untuk aplikasi baru.
- Dukungan pemasangan **paket APT kustom** langsung dari kolom pencarian (mis. ketik `cowsay` atau `btop` lalu tekan **Pasang**).
- Tombol **Sinkron** untuk memindai langsung paket kurasi yang sudah terpasang di dalam Ubuntu menggunakan `dpkg -s`.
- Daftar aplikasi terpasang tersimpan persisten di DataStore dan otomatis muncul di **Taskbar**, **Desktop**, **Menu Start**, dan **Beranda Mobile**.

### 4. Status Loading Persisten & Callback Termux
- Saat menjalankan tugas yang dipantau (pemasangan OS, pemasangan/penghapusan paket, update OS, pemasangan desktop GUI, atau sinkronisasi paket), Ubuntu Mobile menyimpan status tugas di **DataStore**, membuka layar Termux agar progres terlihat, dan menampilkan overlay loading saat pengguna kembali sebelum proses selesai.
- Ketika perintah di Termux selesai, perintah callback `am start` otomatis mengembalikan hasil (`exit_code` atau `synced_pkg_ids`) ke `MainActivity` untuk menutup loading, memperbarui daftar aplikasi terpasang, dan menampilkan notifikasi snackbar.

### 5. Fitur Pendukung Lainnya
- **Terminal Multi-Sesi:** tab sesi ganda, ganti nama sesi, riwayat perintah, cuplikan perintah cepat (snippets), parser ANSI, tombol ekstra (`ESC`, `CTRL`, `ALT`, `TAB`, panah), getar haptik, salin/bagikan output, dan toggle mode kirim ke Ubuntu.
- **File Saya:** peramban file di direktori kerja (`HOME`) Ubuntu Mobile.
- **Aplikasi Android:** daftar dan peluncur aplikasi Android yang terpasang di perangkat.
- **Koneksi Termux:** pilihan distro (`proot-distro`), pemeriksaan status Termux, izin `RUN_COMMAND`, dan tautan rilis resmi Termux di GitHub.
- **Setelan:** pilihan mode tampilan (**Desktop (Windows)** / **Mobile (HP)**), 5 tema warna terminal (**Windows Mica**, **Obsidian Emerald**, **Tokyo Night**, **Dracula**, **Amber CRT**), ukuran font, gaya kursor, tombol ekstra, haptik, manajemen cuplikan, dan riwayat perintah.
- **Pusat Izin & Layar Power:** alur onboarding izin saat pertama kali digunakan dan layar boot/power untuk menyalakan atau memasang distro Ubuntu.

---

## Arsitektur & Alur Kerja

```text
+-------------------------------------------------------------------+
|                     Ubuntu Mobile (Android App)                   |
|  Windows 11 Mica Desktop Shell  /  Mobile Ubuntu Shell            |
|  - Start Menu, Taskbar, Desktop Shortcuts, App Store, Settings    |
|  - Built-in Terminal (multi-session) & File Manager               |
|  - Built-in Layar GUI Ubuntu (WebView -> http://127.0.0.1:6080)   |
+-------------------+---------------------------+-------------------+
                    |                           ^
     RUN_COMMAND    |                           | am start callback
     (Intent)       v                           | (task_done, exit_code,
+-------------------+---------------------------+  synced_pkg_ids)
|                  Termux (com.termux)                              |
|  - bash -lc "..."                                                 |
|  - proot-distro login <distro> -- sh -c '...'                     |
+-------------------+-----------------------------------------------+
                    |
                    v
+-------------------------------------------------------------------+
|              Container Ubuntu Asli (proot-distro)                 |
|  - Paket APT (CLI & GUI)                                          |
|  - tigervnc-standalone-server (:1 -> 127.0.0.1:5901, localhost)   |
|  - websockify + noVNC (127.0.0.1:6080 -> 127.0.0.1:5901)          |
|  - Desktop XFCE & aplikasi GUI (DISPLAY=:1)                       |
+-------------------------------------------------------------------+
```

> **Ringkasan perilaku layar:**
> - **Desktop GUI & aplikasi GUI** (setelah komponen GUI terpasang) berjalan di latar belakang dan tampil langsung di dalam jendela **Layar GUI Ubuntu** tanpa membuka aplikasi lain.
> - **Pemasangan OS/paket pertama kali, update OS, sinkronisasi `dpkg -s`, serta aplikasi CLI** membuka layar Termux agar progres/interaksi terminal asli terlihat langsung, lalu kembali ke Ubuntu Mobile saat selesai.

---

## Katalog Aplikasi Ubuntu Bawaan

### Aplikasi GUI Desktop (membuka di jendela Layar GUI)
| Nama | Paket APT | Perintah Jalankan | Keterangan |
| --- | --- | --- | --- |
| XFCE Terminal | `xfce4-terminal` | `xfce4-terminal` | Terminal grafis Ubuntu |
| Thunar Files | `thunar` | `thunar` | Manajer file grafis XFCE |
| Mousepad | `mousepad` | `mousepad` | Editor teks grafis ringan |
| Firefox | `firefox` | `firefox` | Browser web desktop |
| GIMP | `gimp` | `gimp` | Editor gambar desktop |

### Aplikasi CLI (membuka di Termux)
| Nama | Paket APT | Perintah Jalankan | Kategori |
| --- | --- | --- | --- |
| Python 3 | `python3 python3-pip python3-venv` | `python3` | Developer |
| Node.js | `nodejs npm` | `node` | Developer |
| Git & Build | `git curl wget build-essential` | `git --version` | Developer |
| Neovim | `neovim` | `nvim` | Developer |
| Nano Editor | `nano` | `nano` | Developer |
| SQLite 3 | `sqlite3` | `sqlite3 --version` | Developer |
| htop | `htop fastfetch` | `htop` | Utilitas |
| tmux | `tmux` | `tmux` | Utilitas |
| OpenSSH | `openssh-client` | `ssh -V` | Jaringan |
| FFmpeg | `ffmpeg` | `ffmpeg -version` | Multimedia |

Selain daftar di atas, paket APT lain dapat dipasang dengan mengetik nama paket langsung di kolom pencarian **Aplikasi Ubuntu**.

---

## Struktur Proyek

```text
app/src/main/
├── AndroidManifest.xml
├── java/com/example/
│   ├── MainActivity.kt                  # Entry point, singleTask intent callback, root switcher
│   ├── data/
│   │   ├── local/
│   │   │   ├── Entities.kt              # Entity Room (packages, history, releases, snippets)
│   │   │   ├── TermKitDao.kt            # DAO Room
│   │   │   ├── TermKitDatabase.kt       # Database Room & data awal
│   │   │   └── TerminalPreferences.kt   # DataStore (settings, activeTask, installedUbuntuApps, guiDesktopInstalled)
│   │   ├── remote/
│   │   │   ├── AptPackagesParser.kt     # Parser daftar paket APT
│   │   │   ├── TermuxApiModels.kt       # Model API GitHub / Termux
│   │   │   └── TermuxRemoteService.kt   # Klien Retrofit/OkHttp
│   │   └── repository/
│   │       └── TermuxRepository.kt      # Abstraksi data lokal & remote
│   ├── terminal/
│   │   ├── AnsiParser.kt                # Pewarnaan kode ANSI
│   │   ├── ShellEngine.kt               # Mesin shell lokal internal
│   │   ├── TerminalModels.kt            # Model sesi, baris, kursor
│   │   └── TermuxBridge.kt              # Integrasi RUN_COMMAND, status Termux, DownloadManager
│   └── ui/
│       ├── components/
│       │   └── TerminalComponents.kt    # Komponen UI terminal (extra keys, baris output)
│       ├── os/
│       │   ├── AndroidAppsContent.kt    # Peluncur aplikasi Android
│       │   ├── DesktopModels.kt         # Enum OsAppId, OsWindowState, token warna shell
│       │   ├── FileManagerWindow.kt     # Peramban file dalam jendela
│       │   ├── GuiDesktopWindow.kt      # Penampil desktop GUI lokal (noVNC WebView)
│       │   ├── MobileUbuntuShell.kt     # Shell mode Mobile (HP)
│       │   ├── OsWindowFrame.kt         # Bingkai jendela bergaya Windows 11
│       │   ├── PermissionCenterScreen.kt# Alur izin awal
│       │   ├── StartMenuOverlay.kt      # Menu Start Windows 11
│       │   ├── TermuxTaskLoadingOverlay.kt # Overlay loading tugas Termux persisten
│       │   ├── UbuntuAppsCatalog.kt     # Katalog aplikasi GUI & CLI kurasi
│       │   ├── UbuntuPowerScreen.kt     # Layar boot/power & pemasangan distro
│       │   └── WindowsDesktopShell.kt   # Shell Desktop Windows 11 (taskbar, desktop icons, window manager)
│       ├── screens/
│       │   ├── SettingsScreen.kt        # Pengaturan tampilan, tema, terminal, cuplikan, riwayat
│       │   ├── TerminalScreen.kt        # Layar terminal multi-sesi
│       │   ├── UbuntuScreen.kt          # Koneksi Termux & manajemen distro
│       │   └── UbuntuSoftwareScreen.kt  # Toko paket APT, sinkronisasi, buka/hapus aplikasi
│       ├── theme/
│       │   ├── Color.kt                 # Skema warna (default: Windows Mica)
│       │   ├── Theme.kt                 # Material 3 Theme wrapper
│       │   └── Type.kt                  # Tipografi Plus Jakarta Sans & JetBrains Mono
│       └── viewmodel/
│           └── TermKitViewModel.kt      # StateFlow, aksi Termux, GUI server, sinkronisasi paket
└── res/
    └── xml/
        ├── backup_rules.xml
        ├── data_extraction_rules.xml
        └── network_security_config.xml  # Cleartext HTTP khusus 127.0.0.1 & localhost
```

---

## Prasyarat & Konfigurasi Termux

Agar Ubuntu Mobile bisa menjalankan Ubuntu asli di perangkat Android:

1. **Pasang aplikasi Termux** (`com.termux`) — disarankan dari rilis resmi GitHub Termux atau F-Droid (bukan versi Play Store lama).
2. **Aktifkan akses aplikasi eksternal di Termux:**
   ```bash
   mkdir -p ~/.termux
   echo "allow-external-apps = true" >> ~/.termux/termux.properties
   termux-reload-settings
   ```
3. **Berikan izin `RUN_COMMAND`:**
   Saat diminta pada **Pusat Izin** (atau lewat Setelan Aplikasi Android → Ubuntu Mobile → Izin), aktifkan izin untuk menjalankan perintah di lingkungan Termux.
4. **Siapkan `proot-distro`:**
   ```bash
   pkg update -y && pkg install -y proot-distro
   ```
   Distro Ubuntu kemudian dapat dipasang langsung dari layar **Power** Ubuntu Mobile atau melalui menu **Koneksi Termux**.

---

## Cara Menggunakan

1. **Onboarding Izin:** selesaikan layar Pusat Izin saat aplikasi pertama kali dibuka.
2. **Nyalakan / Pasang Ubuntu:** pada layar Power, pasang distro pilihan (default `ubuntu`) atau tekan tombol nyala jika sudah terpasang.
3. **Pasang Aplikasi Ubuntu:**
   - Buka **Aplikasi Ubuntu** dari Desktop, Taskbar, atau Menu Start.
   - Pilih tab **GUI Desktop** untuk memasang aplikasi grafis atau kategori lain untuk alat CLI.
   - Ketik nama paket apa pun di kolom pencarian jika ingin memasang paket APT kustom.
   - Tekan ikon **Sinkron** di kanan atas untuk mendeteksi paket yang sudah pernah dipasang langsung lewat Termux.
4. **Buka Layar GUI Ubuntu:**
   - Buka ikon **Layar GUI** di Desktop/Taskbar/Menu Start.
   - Tekan **Pasang & Jalankan Desktop GUI** (hanya perlu sekali untuk mengunduh XFCE, TigerVNC, dan noVNC).
   - Setelah server aktif (`127.0.0.1:6080`), desktop XFCE akan tampil otomatis di dalam jendela tersebut.
5. **Ganti Mode Tampilan:** tekan ikon HP di system tray taskbar (atau melalui **Setelan → Tampilan → Mode Tampilan**) untuk beralih antara **Desktop (Windows)** dan **Mobile (HP)**.

---

## Deep Link & Intent Callback

`MainActivity` menggunakan `android:launchMode="singleTask"` dan menerima intent berikut:

- **Skema URI:** `ubuntu-desktop://desktop` atau `ubuntu-desktop://mobile`
- **Parameter / Extras yang didukung:**

| Extra / Query Param | Tipe | Fungsi |
| --- | --- | --- |
| `mode` | `String` | `"desktop"` atau `"mobile"` untuk mengatur mode tampilan |
| `distro` | `String` | Nama distro aktif (mis. `"ubuntu"`, `"debian"`) |
| `booted` | `Boolean` | Menandai distro sudah terpasang, melewati onboarding, dan membuka desktop |
| `task_done` | `Boolean` | Menandai tugas Termux yang sedang berjalan sudah selesai |
| `task_id` | `String` | ID tugas untuk mencocokkan task aktif di DataStore |
| `exit_code` | `Int` | Kode keluar proses (`0` = berhasil) |
| `synced_pkg_ids` | `String` | Daftar ID paket terdeteksi hasil pemindaian `dpkg -s` (dipisah koma) |

Contoh alias otomatis yang ditambahkan ke `~/.bashrc` saat instalasi OS:
```bash
alias ubuntu-ui="am start -n com.aistudio.termkit.qvzxkm/com.example.MainActivity --es mode desktop --ez booted true"
```

---

## Penyimpanan Data

- **DataStore (`termkit_prefs`):**
  - Preferensi tema, font, gaya kursor, ekstra tombol, getar, arsitektur, URL mirror.
  - Status `activeDistro`, `uiMode`, `ubuntuInstalled`, `guiDesktopInstalled`, `permissionOnboardingDone`.
  - Status `activeTask` (persisten sehingga loading tetap aktif saat kembali dari Termux).
  - Daftar `installedUbuntuApps` dalam format JSON (`org.json`) termasuk metadata `isCustom` dan `isGui`.
- **Room Database:**
  - Menyimpan data paket Termux hasil sinkronisasi, riwayat perintah (`CommandHistoryEntity`), cuplikan perintah (`QuickSnippetEntity`), dan rilis Termux (`TermuxReleaseEntity`).

---

## Keamanan & Batasan Teknis

### Perlindungan yang Diterapkan
- **Loopback-only untuk GUI Lokal:** server `vncserver` dijalankan dengan opsi `-localhost yes` (`127.0.0.1:5901`) dan `websockify` diikat khusus ke `127.0.0.1:6080` sehingga tidak terbuka ke jaringan Wi-Fi/LAN.
- **Network Security Config ketat:** `res/xml/network_security_config.xml` memblokir HTTP cleartext secara global (`cleartextTrafficPermitted="false"`) dan hanya mengizinkannya ke `127.0.0.1` serta `localhost`.
- **Pembatasan WebView:** penampil **Layar GUI Ubuntu** mengunci navigasi hanya ke `http://127.0.0.1:6080` / `http://localhost:6080`, menonaktifkan `allowFileAccess`, `allowContentAccess`, dan geolokasi, menetapkan `MIXED_CONTENT_NEVER_ALLOW`, serta mengaktifkan Safe Browsing pada Android 8.0+ (API 26+).
- **Unduhan Aman:** `TermuxBridge.downloadFileToDownloads` hanya mengizinkan tautan berskema `https`.

### Batasan Teknis yang Perlu Diketahui
- **Bukan X11 Server Native C/NDK:** tampilan GUI menggunakan jembatan lokal TigerVNC + noVNC di dalam `WebView`. Pendekatan ini ringan untuk diintegrasikan di aplikasi Kotlin/Compose, namun kelancaran grafis/animasi tidak secepat server X11 native (seperti Termux:X11 berbasis Xorg/lorie + shared memory GPU).
- **Mesin Linux Tetap Memakai Termux:** pembatasan keamanan Android (W^X / SELinux) membuat `proot-distro` tidak dibundel langsung di APK standar ini, sehingga Termux tetap dibutuhkan sebagai runtime Linux di perangkat.
- **Pemisahan Shell & Sesi:** UI Windows 11 di luar jendela **Layar GUI Ubuntu** adalah antarmuka Android (Jetpack Compose) untuk mengelola file, terminal, koneksi, dan aplikasi; sistem operasi Ubuntu grafis penuh berjalan di dalam jendela **Layar GUI Ubuntu**.
- **Perintah Aplikasi Kustom:** aplikasi kustom yang ditambahkan lewat pencarian APT diasumsikan memiliki nama binari sama dengan nama paketnya dan dijalankan sebagai CLI di Termux.

---

## Teknologi & Dependensi

- **Bahasa:** Kotlin
- **UI:** Jetpack Compose, Material 3, Material Icons Extended
- **Arsitektur:** MVVM (`ViewModel`, `StateFlow`, `collectAsStateWithLifecycle`)
- **Penyimpanan:** Room Database (KSP), Jetpack DataStore Preferences
- **Jaringan & Serialisasi:** Retrofit, OkHttp, Logging Interceptor, Moshi (KSP codegen), `org.json`
- **Asinkron:** Kotlin Coroutines & Flow
- **Konfigurasi SDK:** `minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`, Java `11`
- **Application ID:** `com.aistudio.termkit.qvzxkm` (namespace: `com.example`)
- **Pengujian:** JUnit, Robolectric, Compose UI Test

> **Catatan Secrets Gradle Plugin:** proyek menggunakan file `.env.example` sebagai default properties plugin `secrets`. Tidak ada API key eksternal yang diwajibkan untuk fitur inti Ubuntu Mobile.

---

## Build & Pengujian

Gunakan Gradle Wrapper dari root proyek:

```bash
# Build APK Debug
./gradlew :app:assembleDebug

# Menjalankan unit test & Robolectric test
./gradlew :app:testDebugUnitTest
```

### Izin Android yang Digunakan
- `INTERNET` & `ACCESS_NETWORK_STATE` — pengecekan rilis/mirror dan koneksi loopback lokal noVNC.
- `com.termux.permission.RUN_COMMAND` — mengirim perintah langsung ke Termux.
- `POST_NOTIFICATIONS` — notifikasi unduhan dan status tugas.
- `<queries>` — deteksi paket `com.termux`, `com.termux.x11`, `com.gaurav.avnc`, `com.realvnc.viewer.android`, serta daftar aplikasi peluncur Android.
