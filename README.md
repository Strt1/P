# App Keeper

Prototipe Android hybrid: UI Kotlin, logika pemilihan aplikasi Rust, dan opsi whitelist Doze dengan izin root. Whitelist Doze dapat mengurangi pembatasan saat idle, tetapi **tidak dapat menjamin aplikasi lain tidak dibunuh** oleh Android/OEM atau low-memory killer.

## Build

Perlu Android SDK platform 35, JDK 17+, Gradle 8.9+, Rust, target Rust `aarch64-linux-android` dan `armv7-linux-androideabi`, serta `cargo-ndk`.

```sh
rustup target add aarch64-linux-android armv7-linux-androideabi
cargo install cargo-ndk
gradle assembleRelease
```

APK unsigned akan dibuat di `app/build/outputs/apk/release/app-release-unsigned.apk`. APK unsigned belum dapat dipasang di ponsel sampai ditandatangani.

Di aplikasi: pilih aplikasi dan aktifkan Zero-latency Engine untuk langsung menerapkan whitelist Doze serta menandai aplikasi aktif melalui root. Menonaktifkannya menghapus whitelist. Ini mode eksperimental, bukan jaminan latensi nol atau pencegahan low-memory kill.