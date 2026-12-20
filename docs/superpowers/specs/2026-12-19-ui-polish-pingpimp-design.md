# SoNara UI Polish — 2026-12-19 Design

## Intent

Lima perubahan UI untuk cabang `feat/google-login-v3`, mengikuti aturan
AGENTS.md: default strings.xml saja yang boleh disentuh (locale lain tidak),
Material 3 / M3 Expressive pakai theme tokens, tanpa Gradle lokal (verifikasi
via GitHub Actions), satu nightly note per PR (append ke
`2026-12-18-feat-google-login-v3.md`).

## Goals

1. Header Music di tab music: hanya huruf awal kapital (bukan ALL CAPS).
2. Tab About SoNara: card A-EDev dijadikan 1 card terpisah tepat di bawah card
   fuckyoustan; deskripsi A-EDev jadi "Creator of Flow" (bukan SoNara).
3. Ganti tab Reddit menjadi Telegram → `https://t.me/EverythingAboutArchive`.
4. Website untuk sekarang menuju repo GitHub
   (`https://github.com/fuckyoustan/SoNara`) karena website belum ada.
5. Navigasi floating + label tab selected bergaya navigasi floating PingPimp
   (`https://github.com/fuckyoustan/PingPimp.git`).

## Non-goals / Anti-goals

- Tidak menyentuh strings.locale lain.
- Tidak mengubah setting user nav yang ada (als labels ALWAYS/SELECTED/NEVER,
  scrub, fold-on-shrink, overflow More, posisi container).
- Tidak mengubah navigasi standard (non-floating) style.
- Tidak mengubah sharedArtwork/download/now-playing, komentar, mini-player.

## Constraints

- Default resource file saja.
- M3/M3E theme tokens.
- `git diff --check` + `python .github/scripts/nightly_notes.py --check` lolos.
- Push ke `feat/google-login-v3`; verifikasi build/test via GitHub Actions.

## Approaches

- **Music header case:** bukan edit semua locale (dilarang). Sentence-case di
  saat tampil via helper `String.firstCapitalized()` (menggunakan
  `Locale.Category.DISPLAY` / `Locale.ROOT`) di `EnhancedMusicScreen.kt:172`:
  `"MUSIC"` → `"Music"`, `"MUSIK"` → `"Musik"`. Default string tetap "MUSIC".
  Locale Catalogs berisi `private fun String.capitalized(locale)` siap tiru.
  Dipilih: sentuhan terkecil, satu lokasi tampil, terjemahan tetap utuh.
- **About creator:** pindah row `AboutIndex.originalCreator` ke group
  `about.creator` — jadi `group("about.creator")` berisi dua `row(...)`
  (fuckyoustan + A-EDev), hapus group `about.other`. Ubah string role A-EDev
  ke "Creator of Flow". `CreatorRow` dipakai kedua card; tetap
  `SegmentedListItem` yang otomatis jadi card terpisah langsung di bawah
  karena baris kedua di group yang sama. Update `settings_keywords_about`.
- **Reddit → Telegram:** hapus/replace icon Reddit, tambah `IconTelegram`
  (pola Builder `ImageVector` sama seperti `IconReddit`/`IconPatreon` di
  `BrandIcons.kt`, path Telegram 24x24). Ganti `nav(AboutIndex.reddit ...)`
  → `nav(AboutIndex.telegram ..., icon=IconTelegram, onClick=open(TELEGRAM_URL))`.
  Update `AboutIndex` (entry, label string, subtitle), string default,
  `settings_keywords_about` (ganti "reddit" → "telegram").
- **Website → GitHub:** ubah `WEBSITE_URL` → `GITHUB_URL` value
  `https://github.com/fuckyoustan/SoNara`; subtitle
  `about_website_address` jadi alamat repo. Label "Website" dipertahankan.
- **Floating nav PingPimp style:** ubah `FlowFloatingNavigationBar` dan
  `FloatingNavItem` agar visual mengikuti PingPimp:
  - Container tetap M3 `HorizontalFloatingToolbar` (anti-slop: pakai
    komponen platform), atau ganti ke `Surface(shape=stadium,
    color=surfaceContainer, shadowElevation=8.dp)` — keputusan: tetap pakai
    `HorizontalFloatingToolbar` karena sudah ada, kecil diff.
  - Setiap item jadi pill: selected = `primary` bg + `onPrimary` content +
    label di samping ikon (animated `animateColorAsState` + scale 1.1f saat
    selected, 0.95f saat pressed, spring MediumBouncy); unselected =
    `surfaceContainerLow` bg + `onSurfaceVariant` content, icon-only.
  - `labels` setting tetap berfungsi: `ALWAYS` → mode BELOW (label di bawah
    semua ikon), `SELECTED` → mode PingPimp label di samping ikon hanya saat
    selected, `NEVER` → icon-only. Geometry existing (`FloatingNavGeometry`)
    dipertahankan selaras pilihan ini.
  - Buang traveling indicator di idel; hanya tampil saat scrub (opsional).
  - `height 48.dp`, `defaultMinSize(minWidth=48.dp)`,
    `clip(RoundedCornerShape(24.dp))`, `padding(horizontal=12.dp)`.
  - `FlowNavigationBarScreen` / `NavigationBarScreen` string setting tidak
    berubah.

## Bagian yang diputuskan oleh user

- Gaya PingPimp cuma label di selected; setting labels ALWAYS/SELECTED/NEVER
  tetap dihormati (user memilih "Ikut setting labels").

## Yang tersisa untuk builder

- Path Telegram 24x24 akurat sebagai `ImageVector`.
- Ukuran/animation token M3E sesuai motionScheme yang ada.
- Memastikan `FlowFloatingNavigationBarTest` / `FloatingNavGeometryTest` yang
  ada tetap lulus (jangan dicabut).
