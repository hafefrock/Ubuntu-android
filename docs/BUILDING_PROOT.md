# Membangun biner `proot` statis untuk Ubuntu Mobile

Ubuntu Mobile menjalankan Ubuntu langsung di dalam proses app sendiri lewat
`ProotRuntime.kt`, tanpa Termux. Supaya itu bisa berjalan, app butuh biner
`proot` yang:

1. Dikompilasi untuk arsitektur Android (`arm64-v8a` wajib; `armeabi-v7a`
   opsional untuk perangkat 32-bit lama).
2. **Statis atau nyaris statis** (proot sendiri + `libtalloc`), karena
   pustaka sistem Android (Bionic) bukan glibc dan tidak kompatibel
   dengan proot yang dibangun untuk glibc biasa.
3. Ditaruh sebagai `libproot.so` (bukan `proot`) di bawah
   `app/src/main/jniLibs/<abi>/libproot.so`.

Kenapa harus bernama `libproot.so` dan di folder `jniLibs`? Karena APK
Android hanya mengizinkan file native yang diekstrak ke folder yang bisa
dieksekusi (`nativeLibraryDir`) kalau namanya mengikuti pola `lib*.so` dan
ada di `jniLibs/<abi>/`. Ini trik umum yang juga dipakai Termux dan
UserLAnd untuk membawa biner non-Java di dalam APK.

## Opsi A — pakai biner proot dari proyek Termux (tercepat)

Proyek `termux-packages` sudah mem-build proot untuk Android di setiap
rilis paketnya. Pada mesin dengan akses ke `GitHub` dan `termux` package
repo:

```bash
# Ambil .deb proot dari repo paket Termux untuk arsitektur yang diinginkan
# (aarch64 untuk arm64-v8a, arm untuk armeabi-v7a), lalu ekstrak biner
# dari dalamnya dengan `ar` + `tar`, karena .deb adalah arsip ar.
ar x proot_*_aarch64.deb
tar xf data.tar.xz
# Biner proot ada di ./data/data/com.termux/files/usr/bin/proot
cp ./data/data/com.termux/files/usr/bin/proot \
   app/src/main/jniLibs/arm64-v8a/libproot.so
```

Ulangi untuk arsitektur `arm` → salin ke `app/src/main/jniLibs/armeabi-v7a/libproot.so`.

> Catatan: biner ini ditautkan terhadap `libc.so` milik Termux sendiri
> (`/data/data/com.termux/files/usr/lib`). Karena kita TIDAK memakai
> Termux, biner ini perlu dibangun ulang supaya statis sepenuhnya (lihat
> Opsi B), atau kita bundel juga `libc++_shared.so` yang sesuai di
> `jniLibs` agar linker Android menemukannya saat memuat `libproot.so`.

## Opsi B — build dari sumber dengan Android NDK (direkomendasikan jangka panjang)

1. Pasang Android NDK (r26 atau lebih baru) di mesin build.
2. Clone sumber:
   - `https://github.com/termux/proot` (fork proot yang sudah disesuaikan
     untuk Android/Bionic — lebih mudah dibanding proot upstream biasa)
   - `https://github.com/termux/talloc` (dependensi proot)
3. Build `talloc` sebagai static library untuk `aarch64-linux-android`
   dan `arm-linux-androideabi` memakai toolchain NDK
   (`$NDK/toolchains/llvm/prebuilt/<host>/bin/clang`).
4. Build `proot` menautkannya secara statis ke `talloc`, dengan target
   Bionic (`-target aarch64-linux-android24`), lalu strip simbol debug.
5. Salin hasil biner ke `app/src/main/jniLibs/<abi>/libproot.so`.

Script build NDK lengkap (toolchain file CMake/Make, flag kompilasi per
ABI) ada di luar cakupan dokumen ini karena bergantung pada versi NDK dan
mesin build masing-masing — tidak dikerjakan oleh asisten AI di sesi ini
karena jaringan sesi ini tidak punya akses ke server distribusi Android
NDK (`developer.android.com` / `dl.google.com`). Build ini perlu
dikerjakan di mesin lokal Anda (PC/laptop) atau di CI (GitHub Actions)
yang punya akses penuh ke internet.

## Rootfs Ubuntu

`ProotRuntime.installDistro()` mengunduh dan mengekstrak tarball rootfs
resmi Ubuntu, misalnya dari:

```
https://partner-images.canonical.com/core/<versi>/current/ubuntu-<versi>-core-cloudimg-<arch>-root.tar.gz
```

Pilih `arch` sesuai ABI: `arm64` untuk `arm64-v8a`.

## Status saat ini

- [x] Kode `ProotRuntime.kt` (unduh rootfs, ekstrak, jalankan proses tanpa
      Termux) — selesai di PR ini.
- [ ] Biner `libproot.so` per ABI — BELUM ada di repo ini, harus
      ditambahkan manual mengikuti panduan di atas sebelum fitur ini bisa
      dibangun dan dijalankan.
- [ ] Menyambungkan `TermKitViewModel` ke `ProotRuntime` sebagai pengganti
      `TermuxBridge` — tahap berikutnya.
