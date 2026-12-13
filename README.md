# Terjemah

Aplikasi Android kecil (±40 KB) untuk menerjemahkan teks Inggris ↔ Indonesia langsung dari menu teks, tanpa pindah aplikasi.

## Cara pakai

1. Blok teks di aplikasi mana pun (Chrome, Threads, Instagram, WhatsApp, dll.).
2. Pilih **Terjemahkan** di menu yang muncul (kadang ada di balik tombol ⋮).
3. Popup muncul dari bawah layar dan berisi:
   - terjemahan (arah bahasa dideteksi otomatis);
   - **💡 Penjelasan** untuk slang, idiom, dan singkatan;
   - tombol **Salin**, **Formal/Santai**, **Ulangi**, dan **Ganti** (hanya muncul di kolom yang bisa diedit; teks yang diblok langsung ditukar dengan terjemahannya).
4. Ketuk di luar popup atau tekan Back untuk kembali.

Teks juga bisa diketik atau ditempel langsung di layar utama aplikasi.

## Mesin terjemahan

Aplikasi mencoba mesin berurutan. Kalau satu gagal atau kuotanya habis, aplikasi otomatis pindah ke berikutnya:

| Urutan | Mesin | Perlu key | Penjelasan slang | Kuota gratis |
|---|---|---|---|---|
| 1 | Gemini `gemini-3.5-flash-lite` | Ya | Ya | ±500 permintaan/hari |
| 2 | Groq `openai/gpt-oss-120b` | Ya | Ya | 1.000 permintaan/hari |
| 3 | Google Translate (tidak resmi) | Tidak | Tidak | Tidak resmi, bisa dibatasi |

Tanpa key apa pun, aplikasi tetap berjalan memakai Google, tetapi tanpa penjelasan slang.

### Membuat API key (gratis, tanpa kartu kredit)

- **Gemini**: buka <https://aistudio.google.com/apikey>, login dengan akun Google, lalu pilih *Create API key*.
- **Groq**: buka <https://console.groq.com/keys>, login, lalu pilih *Create API Key*.

Tempel key di layar utama aplikasi, lalu tekan **Tes**. Key disimpan terenkripsi (Android Keystore) hanya di HP Anda.

Catatan privasi: teks yang dikirim ke Gemini versi gratis boleh dipakai Google untuk memperbaiki produknya.

## Pasang di HP

1. Buka <https://github.com/alwaysYSL/translate/releases/latest> dari HP.
2. Unduh file `terjemah-*.apk`.
3. Buka file itu. Kalau diminta, izinkan "Instal aplikasi tak dikenal" untuk browser atau file manager yang Anda pakai.

Versi baru bisa dipasang menimpa versi lama, karena setiap APK ditandatangani dengan kunci yang sama.

## Build

APK dibuat otomatis oleh GitHub Actions (`.github/workflows/build.yml`):
- setiap push ke `main` menerbitkan Release baru;
- setiap PR menghasilkan APK di tab *Actions → Artifacts*.

Secrets yang dibutuhkan repo: `SIGNING_KEYSTORE_BASE64` (keystore PKCS12 dalam base64, alias `terjemah`) dan `SIGNING_PASSWORD`.

Build lokal: `./gradlew assembleRelease` (JDK 17+, Android SDK 36).
