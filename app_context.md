# Nescaffee Kasir POS — Konteks Aktual Codebase (`v2.0.8`)

> Dokumen referensi tunggal yang diverifikasi langsung dari file workspace aktual pada `2026-12-29` (Build `v2.0.8` / `versionCode = 9`). Tidak ada nilai rahasia/password/API key yang dicantumkan.

## 1. Identitas Proyek & Versi Stack Aktual

| Item | Nilai Aktual |
|---|---|
| Nama Aplikasi | `Nescaffee Kasir` |
| `applicationId` / `namespace` | `com.aistudio.nescoffee.kasirpos` (ejaan `nescoffee`) |
| `versionName` / `versionCode` | `2.0.8` / `9` |
| `minSdk` / `targetSdk` / `compileSdk` | `24` / `37` / `37` (minorApiLevel `0`) |
| Gradle Wrapper | `9.3.1` |
| AGP | `9.1.1` |
| Kotlin / KSP | `2.4.21` / `2.3.14` |
| Compose BOM | `2026.06.01` |
| Material 3 & Icons | Managed by BOM (`material3`, `material-icons-core`, `material-icons-extended`) |
| Lifecycle / Activity Compose | `2.8.7` / `1.10.1` |
| Room (`runtime`, `ktx`, `compiler`) | `2.7.0` |
| DataStore Preferences | `1.1.7` (`nescoffee_settings`) |
| Coroutines (`core`, `android`, `test`) | `1.10.2` |
| Moshi (`kotlin`, `codegen`) | `1.15.2` |
| Coil Compose | `2.7.0` |
| ZXing Core | `3.5.3` |
| WorkManager (`work-runtime-ktx`) | `2.10.0` |
| Firebase BOM | `35.1.0` (`firebase-auth`, `firebase-firestore`) |
| Credential Manager / Google ID | `1.5.0` / `1.1.1` |
| Testing | JUnit `4.13.2`, Robolectric `4.16.1`, AndroidX Test Core `1.6.1`, JUnit Ext `1.3.0` |
| Secrets Plugin / Google Services Plugin | `2.0.1` / `4.5.0` (`MissingGoogleServicesStrategy.WARN`) |

## 2. Status Konfigurasi, Rahasia & Build Release

| File / Artefak | Status Aktual |
|---|---|
| `app/google-services.json` | **Ada & Terprovisikan** (`project_id = gen-lang-client-0436417891`, `package_name = com.aistudio.nescoffee.kasirpos`, `certificate_hash = cefd263b27c9646223505a49842e398bcc216392`) |
| `app/src/main/res/values/firebase_applet_config.xml` | **Ada** (`firestore_database_id = ai-studio-android-nescoffe-c8752eb6-1310-4b5c-9149-cf424a3b6af2`) |
| `firebase-blueprint.json`, `firestore.rules`, `firebase.json`, `firestore.test.js` | **Ada & Rules Deployed** (mengizinkan `schemaVersion` `1..10`) |
| `keystore.properties` / `app/*.jks` | **Tidak ada** → Release APK memakai fallback `debugConfig` (`debug.keystore`) |
| Build Flags | `-Pr8FastMode=true` (menambahkan `proguard-r8-fast.pro`), `-PskipR8=true` (nonaktif minify/shrink) |
| Build Command Verified | `./gradlew :app:testDebugUnitTest --no-daemon` lalu `./gradlew :app:exportSignedReleaseApk -Pr8FastMode=true -x lintVitalRelease --no-daemon` |
| Output Release APK | `app/build/outputs/apk/release/app-release 2.0.8.apk` (disalin ke `public/app-release 2.0.8.apk` & `public/app-release.apk`) |
| Ukuran APK (semua 3 salinan) | `7,708,777` byte |
| SHA-256 APK (semua 3 salinan) | `0def36260c73694f0d36b9af9bccb0680b42d387db15f0ea3766e5b77993afec` |
| `output-metadata.json` | `com.aistudio.nescoffee.kasirpos`, `versionName = "2.0.8"`, `versionCode = 9`, `minSdkVersionForDexing = 24` |
| Penandatangan (`apksigner`) | `CN=Android Debug, O=Android, C=US` (`SHA-1: cefd263b27c9646223505a49842e398bcc216392` cocok dengan `google-services.json`; `SHA-256: 66f6e3d06a3bafb22ecaa70b12ab86f204b604d04f4e19503fc7de2d8990cac8`) |
| Verifikasi `aapt2 dump resources` | 7/7 string Firebase **ADA** di APK R8 (`default_web_client_id`, `firestore_database_id`, `gcm_defaultSenderId`, `google_api_key`, `google_app_id`, `google_storage_bucket`, `project_id`) |
| Unit Test JVM & Robolectric | **38 passed, 0 failed, 0 skipped** (`NescaffeeCoreUnitTest`: 35, `VoiceScriptJsonRobolectricTest`: 3) |
| Audit `TODO` / `FIXME` / `HACK` / paket lama / auth terlarang / `getIdentifier` | **0 temuan** kode aktif di `app/src/main/java` (2 string catatan changelog di `BackupAndIntegrity.kt`) |

## 3. Peta Struktur Source (`73` file `.kt` di `app/src/main/java/com/aistudio/nescoffee/kasirpos/`)

| Paket | File |
|---|---|
| Root | `AppContainer.kt`, `MainActivity.kt`, `NescaffeeApp.kt` |
| `audio/` | `CustomChimeStore.kt`, `GeminiScriptClient.kt` *(v2.0.6)*, `LocalTtsEngine.kt`, `QrisChimeSynthesizer.kt`, `QrisPhraseRenderer.kt` *(v2.0.6)*, `VoiceClipAutoMatcher.kt` *(v2.0.6)*, `VoicePackEngine.kt`, `VoiceScriptGenerator.kt` *(v2.0.6)*, `VoiceSequenceModels.kt` *(v2.0.6)* |
| `data/backup/` | `BackupAndIntegrity.kt` (`BackupPayload` `schemaVersion = 6`), `FirebaseCloudBackupManager.kt` |
| `data/db/` | `NescaffeeDatabase.kt` (Room `v4`, `exportSchema = true`, `MIGRATION_1_2`, `MIGRATION_2_3`, `MIGRATION_3_4`) |
| `data/db/dao/` | `CatalogDao.kt`, `OperationsDao.kt`, `PayrollAndVoiceDao.kt`, `SalesDao.kt` |
| `data/db/entity/` | `CatalogEntities.kt`, `OperationsEntities.kt`, `PayrollAndVoiceEntities.kt`, `SalesEntities.kt` |
| `data/repository/` | `PosRepository.kt` |
| `data/settings/` | `SettingsModels.kt`, `SettingsRepository.kt` |
| `domain/` | `BusinessCalculators.kt`, `DomainCalculators.kt` |
| `qris/` | `BootReceiver.kt`, `QrisKeepAliveService.kt`, `QrisListenerBinder.kt`, `QrisNotificationListenerService.kt`, `QrisNotificationParser.kt` |
| `ui/components/` | `AppOverlays.kt`, `CoreComponents.kt`, `CustomGradientTemplateDialog.kt` *(baru v2.0.6)*, `DefaultCupSheet.kt` *(v2.0.3)*, `DetailedReportChart.kt` *(v2.0.3)*, `HybridSidebarAndChrome.kt`, `ManagePromoGroupsSheet.kt` *(v2.0.5)*, `QrisPhraseSection.kt` *(baru v2.0.6)*, `ValidationAndSessionComponents.kt`, `VoiceBulkImportSheet.kt` *(baru v2.0.6)*, `VoiceRecorderDialog.kt`, `VoiceScriptGeneratorSheet.kt` *(baru v2.0.6)*, `VoiceSequenceEditorSheet.kt` *(baru v2.0.6)* |
| `ui/model/` | `PosUiModels.kt` |
| `ui/motion/` | `AppMotionEngine.kt`, `DisplayRefreshRateController.kt`, `SharedTransitionLocals.kt` |
| `ui/navigation/` | `AppNavigationState.kt` |
| `ui/screens/` | `CatalogAndStockScreens.kt`, `LaporanAndKelolaScreens.kt`, `NewKasirScreen.kt`, `OperationsAndPayrollScreens.kt`, `PayrollSheets.kt` *(v2.0.5)*, `PesananScreen.kt`, `QrisAndDataSettingsScreens.kt`, `SettingsScreens.kt` |
| `ui/shell/` | `MainShell.kt` |
| `ui/theme/` | `Color.kt`, `LiquidGlassModifiers.kt`, `OklabColorInterpolator.kt` *(baru v2.0.7)*, `Theme.kt`, `Type.kt` |
| `ui/viewmodel/` | `KasirViewModel.kt`, `ManageViewModel.kt` |
| `util/` | `CustomBackgroundStorage.kt`, `Formatters.kt`, `ImageDecodeHelper.kt` *(v2.0.5)*, `PayrollSlipExporter.kt` *(v2.0.5)*, `SecureKeyStorage.kt` *(baru v2.0.6)* |
| `work/` | `ReminderWorkers.kt` |

## 4. Database Room (`nescoffee_pos.db` — `version = 4`, `exportSchema = true`, 22 `@Entity`)

- Skema menggunakan `MIGRATION_1_2`, `MIGRATION_2_3`, dan `MIGRATION_3_4` eksplisit (tanpa `fallbackToDestructiveMigration()`), mode jurnal `WRITE_AHEAD_LOGGING`.
- Schema export Room aktif: `app/schemas/com.aistudio.nescoffee.kasirpos.data.db.NescaffeeDatabase/4.json` (`70,149` byte).
- Fresh install tetap kosongan (hanya 4 baris metadata bawaan `voice_packs`).

| Domain | Tabel (22 total) |
|---|---|
| Katalog (10) | `categories`, `menu_items`, `variant_groups`, `variant_options`, `ingredients`, `menu_recipe_items`, `default_recipe_items` *(v3)*, `menu_default_recipe_exclusions` *(v3)*, `promo_groups`, `menu_promo_groups` |
| Penjualan & Stok (3) | `orders`, `order_items`, `stock_movements` |
| Operasional (5) | `cashier_sessions`, `cash_ledger`, `expenses`, `daily_closes`, `promos` |
| SDM & Suara (4) | `employees`, `payroll_records`, `voice_packs`, `voice_clips` |

Perubahan skema pada `MIGRATION_3_4` (tanpa backfill saldo gaji lama ke `cash_ledger`):
- Kolom baru `employees.startWorkDate: String? = null`.
- Kolom baru `payroll_records.{checkedDayKeysCsv, totalDaysInPeriod, checkedDaysCount, roundingMode, roundingStep, roundingDelta, manualBonusAmount, bonusNote, deductionNote, paidAt, updatedAt}`.
- Kolom baru `cash_ledger.relatedPayrollId: Long? = null` + index `relatedPayrollId`.

Perubahan skema pada `MIGRATION_2_3`:
- Tabel baru: `default_recipe_items` (unique `ingredientId`, index `(isActive, sortOrder)`, FK `RESTRICT`) dan `menu_default_recipe_exclusions` (PK `(menuItemId, defaultRecipeItemId)`, index `defaultRecipeItemId`, FK `CASCADE`).
- Kolom baru: `menu_recipe_items.overrideMode` (`OVERRIDE` default, `ADD`).
- Tipe ledger baru: `CashLedgerType.KOREKSI_SALDO = "KOREKSI_SALDO"` (menyimpan delta bertanda `actualBalance - systemBalance`).

Perubahan skema sebelumnya pada `MIGRATION_1_2`:
- Tabel baru: `promo_groups`, `menu_promo_groups`, `cashier_sessions`.
- Kolom baru: `promos.{buyPromoGroupId, freePromoGroupId}`, `orders.{cashPaidAmount, qrisPaidAmount}`, `order_items.isPromoFree`, `daily_closes.{postedCashDelta, postedQrisDelta, orderCountAtClose}`.
- Normalisasi legacy: `REKENING_QRIS` → `QRIS`, `PERSEN_OMZET` → `PERSEN_LABA`.

## 5. DataStore Preferences (`nescoffee_settings` — **68 keys**)

- Tambahan `v2.0.7` (2 keys tanpa migrasi Room): `card_glass_blur_intensity` (fallback migrasi → `glass_blur_intensity`), `sidebar_card_blur_intensity` (fallback migrasi → `sidebar_glass_blur_intensity`) via `GlassBlurMigrationPolicy.resolve(...)`.
- Tambahan `v2.0.6` (8 keys JSON/state tanpa migrasi Room v5): `custom_gradient_templates_json`, `active_custom_gradient_id`, `qris_phrase_presets_json`, `qris_active_phrase_preset_id`, `qris_phrase_random_enabled`, `qris_custom_voice_tokens_json`, `qris_voice_script_meta_json`, `qris_voice_sequence_json`.
- Tambahan `v2.0.5`: `custom_bg_opacity` (default `1f`), `payroll_rounding_mode` (default `"KE_ATAS"`), `payroll_rounding_step` (default `1000L`).
- Termasuk `qris_custom_chimes_json` (default `"[]"`) untuk chime kustom lokal (`filesDir/custom_chimes/<id>.<ext>`, terdaftar di `res/xml/file_paths.xml`).
- `BackupPayload` (`schemaVersion = 6`, `appVersion = BuildConfig.VERSION_NAME`) mencakup 22 tabel database + 8 field konfigurasi `v2.0.6` + 2 field blur opsional `v2.0.7` (`cardGlassBlurIntensity`, `sidebarCardBlurIntensity`; restore kompatibel mundur `v1`–`v5`). **Tidak pernah menyertakan** Gemini API key (`nescoffee_secure_keys.xml`) maupun file audio biner lokal.

## 6. Navigasi Hybrid & Prioritas Back

- 4 tab utama (`MainTab`): `KASIR`, `PESANAN`, `LAPORAN`, `KELOLA` (pojok kanan atas kosong, tanpa edge-drag kiri di 4 tab, sidebar kiri dibuka lewat ikon hamburger atau swipe dalam inset di layar detail).
- Rute detail (`AppRoute`): `Stok`, `Kas`, `Pengeluaran`, `Promo`, `Karyawan`, `EmployeeDetail(employeeId)`, `MenuResep`, `RingkasanMingguan`, `LaporanBulanan`, `TutupKasir`, `Pengaturan`, `SettingsSub(SettingsSubRoute)`.
- Sub-halaman `SettingsSubRoute` (9): `TOKO`, `TAMPILAN`, `PEMBAYARAN_QRIS`, `SUARA_QRIS`, `BACKUP`, `PENGINGAT`, `FITUR`, `DATA`, `TENTANG`.
- Prioritas Back (`SidebarBackPriority`): `DISMISS_OVERLAY → CLOSE_SIDEBAR → POP_ROUTE → GO_TO_KASIR_TAB → EXIT`.
- Dialog **"Yang Baru di v2.0.8"** (`AppChangelog.ENTRIES.first()`, `versionCode = 9`, 9 entri changelog) tampil otomatis 1× saat upgrade.

## 7. Hotfix `v2.0.8`, `v2.0.7`, Patch `v2.0.6`, `v2.0.5`, Hotfix `v2.0.4` & Fitur Utama `v2.0.3` (Plus Fitur `v2.0.2` Dipertahankan)

### Hotfix `v2.0.8` — Fix Opsi Masuk Google Hilang di Release APK R8
- **Akar masalah yang terbukti lewat `aapt2 dump resources`**:
  - Di `app-release 2.0.7.apk`, `string/default_web_client_id` **dihapus oleh AGP `shrinkResources`** karena `FirebaseCloudBackupManager.kt` sebelumnya membaca string Firebase secara dinamis memakai `resources.getIdentifier(...)` tanpa `res/raw/keep.xml`.
  - Akibatnya `isConfigured(context)` mengembalikan `false` dan `BackupSettingsScreen` (`QrisAndDataSettingsScreens.kt`) menyembunyikan tombol **"Masuk dengan Google"** secara diam-diam.
  - Selain itu, `app/proguard-rules.pro` belum memiliki aturan `-keep` eksplisit untuk Credential Manager, Google ID, GMS Auth, Firebase Auth/Firestore, dan `CloudBackupMeta`.
- **Perbaikan yang diterapkan**:
  - **`app/src/main/res/raw/keep.xml`** *(baru)*: mengunci `@string/google_app_id`, `@string/default_web_client_id`, `@string/project_id`, `@string/gcm_defaultSenderId`, `@string/google_api_key`, `@string/google_storage_bucket`, dan `@string/firestore_database_id` agar kebal `shrinkResources`.
  - **`FirebaseCloudBackupManager.kt`**: menghapus seluruh pemanggilan `getIdentifier(...)`, menggantinya dengan referensi statis `R.string.*` & `FirebaseOptions.fromResource(appContext)`, menambah `FirebaseConfigPolicy` + `FirebaseConfigReport` (murni & teruji unit test), `ensureFirebaseInitialized(context)`, pemeriksaan `GoogleApiAvailability`, dan pesan diagnostik Indonesia yang menyebutkan field kosong spesifik.
  - **`app/proguard-rules.pro`**: menambah `-keep` lengkap untuk `androidx.credentials.**`, `com.google.android.libraries.identity.googleid.**`, `com.google.android.gms.auth.**`, `GoogleApiAvailability`, `ConnectionResult`, `FirebaseApp`, `FirebaseOptions`, `FirebaseOptions$Builder`, `com.google.firebase.auth.**`, `com.google.firebase.firestore.**`, `CloudBackupMeta`, dan `FirebaseCloudBackupManager`.
  - **`QrisAndDataSettingsScreens.kt` (`BackupSettingsScreen`)**: tidak pernah menyembunyikan tombol **"Masuk dengan Google"** (`btn_google_sign_in`) saat belum login; selalu menampilkan baris status `v2.0.8 • Google Play Services • Proyek` dan menampilkan detail field hilang + tombol **"Periksa Ulang Konfigurasi Firebase"** (`btn_recheck_firebase_status`) bila ada masalah konfigurasi.
  - **Bukti `aapt2 dump resources` (`app-release 2.0.8.apk`)**: `default_web_client_id` (`0x7f0f0043`), `firestore_database_id` (`0x7f0f004f`), `gcm_defaultSenderId` (`0x7f0f0050`), `google_api_key` (`0x7f0f0054`), `google_app_id` (`0x7f0f0055`), `google_storage_bucket` (`0x7f0f0057`), dan `project_id` (`0x7f0f009e`) seluruhnya hadir setelah R8 shrinking.
  - **Unit test baru**: `firebaseConfigPolicy_reportsExactMissingFieldsAndReadiness()` + penyesuaian `AppChangelog.ENTRIES.size == 9` (`v2.0.8` / `versionCode = 9`).

### Hotfix `v2.0.7` — 4 Slider Blur Independen, Blur Sidebar Realtime, Transisi Gradasi Oklab & Fix Total Blur Foto Latar
- **Akar masalah yang ditemukan saat audit kode aktual**:
  1. **`Blur Foto Latar` mati di `0%–4%` & datar identik di `5%–100%` (Android 13)**: `ui/theme/LiquidGlassModifiers.kt` masih menyimpan logika lama `v2.0.5` (`settings.customBgBlur > 0.05f && settings.customBgBlurredPath.isNotBlank() -> settings.customBgBlurredPath`) dan `Image(...)` **sama sekali tidak memasang GPU `RenderEffect`** (hanya `.graphicsLayer { alpha = bgOpacity }`). Akibatnya, `0%–4%` memuat `custom_bg.jpg` tajam, sedangkan `5%–100%` memuat satu file statis `custom_bg_blur_*.jpg` yang tidak berubah saat slider digeser.
  2. **`Blur Backdrop Sidebar` melompat**: `ui/components/HybridSidebarAndChrome.kt` memutus blur lewat `!isDragging` & `!motionPaused` dengan radius diskrit tetap, dan `Theme.kt` memblokir `sidebarRenderEffectAllowed` pada mode `HEMAT`.
  3. **Transisi gradasi melompat**: `LiquidGlassModifiers.kt` belum memakai interpolasi perseptual Oklab/`Animatable` dan bercabang `if (settings.gradientDualEnabled)` di `drawWithCache`.
- **Perbaikan yang diterapkan**:
  - **4 Kontrol Blur Independen (`SettingsModels.kt`, `SettingsRepository.kt`, `Theme.kt`, `LiquidGlassModifiers.kt`, `SettingsScreens.kt`)**: memisahkan `GlassSurfaceRole` (`PILL`, `CARD`, `SIDEBAR_CARD`) dengan 4 slider `0%–100%` (`Blur Pill`, `Blur Kartu Utama`, `Blur Backdrop Sidebar`, `Blur Kartu Sidebar`) + tombol `Reset Kaca & Blur` + pratinjau pill & kartu terpisah.
  - **Blur Backdrop Sidebar Realtime (`HybridSidebarAndChrome.kt`, `Theme.kt`)**: radius kontinu `0.6..30.0 dp` diskalakan tiap frame mengikuti `drawerProgress` (`0f..1f`), tanpa bypass `!isDragging`/`!motionPaused`, kuantisasi `0.5 px` + 1 objek `RenderEffect` cache (dilepas `null` saat tertutup), `Shader.TileMode.CLAMP` + `clip = true`, dan tetap aktif pada `MotionLevel.HEMAT` (API 31+).
  - **Transisi Gradasi Oklab (~600 ms) (`OklabColorInterpolator.kt`, `LiquidGlassModifiers.kt`)**: interpolator Björn Ottosson Oklab murni Kotlin di 1 kanvas persisten (`0 ms` hanya untuk `MotionLevel.MATI` atau drag slider interaktif; tetap menganimasikan `~600 ms` pada `MotionLevel.HEMAT`).
  - **Fix Total `Blur Foto Latar` (`CustomBackgroundStorage.kt`, `LiquidGlassModifiers.kt`, `SettingsScreens.kt`)**: 1 composable bersama `CustomBackgroundLayer` dipakai di background global & pratinjau langsung `TampilanSettingsScreen`. Di API 31+, selalu memuat `custom_bg.jpg` (`ARGB_8888`) dengan GPU `RenderEffect` kontinu (`0.5..36.0 dp`, resolusi `0.5 px`, overscan scale anti-tepi, tanpa blokir `EffectLevel`/`MotionLevel`/drag); di API 24–30 memakai cache CPU `fastStackBlur` (`1..28`). Dilengkapi 1 baris diagnostik live (`GPU • X.X dp (Y.Y px) • custom_bg.jpg` / `CPU pre-blur • r=N • <file>`).
  - **UI polish**: `contentPadding = PaddingValues(0.dp)` pada tombol melingkar `SwapHoriz` di `CustomGradientTemplateDialog.kt`.
  - **Backup `schemaVersion = 6` & Changelog `2.0.7` (`versionCode = 8`)**: round-trip `cardGlassBlurIntensity` & `sidebarCardBlurIntensity` + kompatibilitas mundur `v1`–`v5`.

### Patch `v2.0.6` — Blur Latar Realtime, Gradasi Kustom, Teks Kustom QRIS, Naskah AI, Puzzle Urutan, Auto-Match & Firebase
- **Blur Foto Latar Realtime & Transisi Gradasi Halus (`CustomBackgroundStorage.kt`, `LiquidGlassModifiers.kt`)**: pemetaan kontinu tanpa dead-zone (`0f → 0dp`, `0.001f..1f → 0.6f..28f`), GPU `RenderEffect` realtime di API 31+ pada layer latar terpisah (API 24–30 memakai cache ber-revisi `custom_bg_blur_<timestamp>.jpg`), serta animasi warna/opasitas gradasi via `AppMotionEngine.EffectsEasing` di draw phase.
- **Template Gradasi Kustom (`CustomGradientTemplateDialog.kt`, `SettingsScreens.kt`)**: tombol `Tukar Warna`, CRUD template 1 & 2 warna (validasi hex & nama unik), serta penyimpanan JSON di DataStore.
- **Kalimat Pengumuman QRIS Kustom & Token ke-23 (`QrisPhraseRenderer.kt`, `QrisPhraseSection.kt`, `VoicePackEngine.kt`)**: preset `{nominal}`, `{aplikasi}`, `{toko}` dengan random pool anti-pengulangan untuk TTS lokal; penambahan token standar ke-23 (`penutup`) dan token custom bebas.
- **Editor Puzzle Urutan Slot (`VoiceSequenceModels.kt`, `VoiceSequenceEditorSheet.kt`)**: susun urutan suara dengan drag-and-drop & tombol `↑`/`↓`, anchor `{NOMINAL}` wajib aktif 1×, toggle aktif/nonaktif, dan `Tes Susunan` (`tokenizeWithSequence`).
- **Generator Naskah AI & Kunci Terenkripsi (`VoiceScriptGenerator.kt`, `GeminiScriptClient.kt`, `SecureKeyStorage.kt`, `VoiceScriptGeneratorSheet.kt`)**: 3 mode (Offline 5 gaya, Gemini REST `gemini-2.5-flash` dengan BYO API key terenkripsi Android Keystore `AES/GCM/NoPadding` di `nescoffee_secure_keys`, Salin Prompt/Tempel JSON), 21 token angka inti terkunci, dan ekspor `.txt` via `FileProvider`.
- **Impor Massal Auto-Match (`VoiceClipAutoMatcher.kt`, `VoiceBulkImportSheet.kt`)**: pencocokan longest-first word boundary, validasi ukuran (`>512 B`, `<=5 MB`) & durasi (`250..15.000 ms`), deteksi konflik, dan pembuatan token custom otomatis.
- **Firebase Cloud Backup & Backup `schemaVersion = 5`**: `app/google-services.json` terprovisikan ke `gen-lang-client-0436417891` + `DeployRules` selesai; `FirebaseCloudBackupManager` menangani `ApiException` (termasuk status `10` SHA-1 mismatch) & `FirebaseAuthException`.

### Patch `v2.0.5` — Kelola Grup Promo, Payroll Lengkap + Slip, Frosted Blur Sidebar & Fix Decode Foto
- **Kelola Grup Promo (`ManagePromoGroupsSheet.kt`)**: tambah/ganti nama (unik, case-insensitive) dan hapus aman dengan konfirmasi promo `BUY_X_GET_Y` terdampak; dapat dibuka dari `PromoScreen` maupun pintasan `Kelola` di `MenuResepScreen`.
- **Payroll Lengkap + Anti-Refund Fiktif (`PayrollSheets.kt`, `BusinessCalculators.kt`, `PosRepository.kt`)**: dukungan `startWorkDate`, absensi harian prorata, bonus/potongan manual + catatan, pembulatan gaji tersimpan di DataStore (`KE_ATAS`/opsi step), status `DIBAYAR`/`DITAHAN`/`DIBATALKAN`, sinkronisasi `cash_ledger` lewat `relatedPayrollId` (terkunci di `KasScreen` dengan pintasan `Buka Karyawan`), validasi saldo kurang 2 opsi (`InsufficientBalanceException`), dan pemeriksaan integritas non-blocking `"INFO"` untuk gaji legacy yang belum tertaut ledger.
- **Ekspor Slip Gaji (`PayrollSlipExporter.kt`)**: normalisasi nomor WhatsApp, teks slip WA (`com.whatsapp` / `com.whatsapp.w4b` di `<queries>`), PNG `1080px` (`cacheDir/shared_cache/`), dan PDF A4 `595x842` (`filesDir/exports/`) lewat `FileProvider`.
- **Frosted Blur Sidebar & Opasitas Foto Latar (`HybridSidebarAndChrome.kt`, `LiquidGlassModifiers.kt`, `SettingsScreens.kt`)**: `RenderEffect` blur diskrit hanya pada konten belakang saat sidebar terbuka dan tidak sedang di-drag (teks & ikon tetap 100% tajam), serta slider `Opasitas Foto Latar` (`0%–100%` + reset `100%`).
- **Fix Decode Foto (`ImageDecodeHelper.kt`, `CustomBackgroundStorage.kt`, `SettingsScreens.kt`)**: decode 1-stream via `cacheDir/img_tmp/` ke software `ARGB_8888` (`ImageDecoder` API 28+ / `BitmapFactory` API 24–27) dengan pesan error eksplisit + `Log.w`, penulisan `.tmp` atomik, multi-scale decode QRIS (`1600`/`1000`/`640`) + quiet-zone putih `40px`, dan opsi `OpenDocument`.
- **Baseline Profile & Unit Test**: `baseline-prof.txt` diperbarui untuk kelas-kelas baru; `EmptyStateCard` (`CoreComponents.kt`) kini menerima `ctaLabel` dan `onCtaClick` opsional.

### Hotfix `v2.0.4` — Akumulasi HPP Kombinasi Varian Reaktif
- **Akar masalah yang ditemukan saat audit**:
  1. `NewKasirScreen.kt` tidak memanggil `collectAsStateWithLifecycle()` pada `ingredients`, `recipeItems`, `defaultRecipeItems`, dan `menuDefaultRecipeExclusions` padahal seluruh `StateFlow` di `KasirViewModel` memakai `SharingStarted.WhileSubscribed(5_000)`. Akibatnya, `computeUnitHppFor` membaca `.value` yang selalu kosong (`emptyList()`), sehingga `hasAnyRecipe == false` dan `Est. HPP / cup` selalu terjebak di `menu.costEstimate` statis meski `Harga Varian` berubah.
  2. `VariantSheet` memulai pilihan sebagai `emptyList()` (bukan opsi default tiap grup) dan memanggil `viewModel.computeUnitHppFor` di dalam `remember(m.id, chosenOptions)` tanpa dependensi flow resep/bahan.
  3. `EffectiveRecipeCalculator.calculate(...)` memotong `.toLong()` per bahan (bukan jumlah `Double` → `.roundToLong()`), belum menangani fallback legacy `VariantOptionEntity.{ingredientId, ingredientQtyDelta}` untuk opsi yang tidak punya baris `menu_recipe_items`, dan belum punya `resolveUnitHpp(...)` / `defaultOptionsForMenu(...)` sebagai sumber tunggal.
  4. `PosRepository.recalculateAllMenuCostEstimates()` / `recalculateMenuCostEstimate()` mengirim `selectedOptions = emptyList()` alih-alih kombinasi opsi default, dan `createOrder` / `updatePaidOrExistingOrder` belum menghitung ulang `unitHpp`/`lineHpp`/`hppTotal` segar dari DB di dalam transaksi.
  5. `MenuResepScreen` hanya menampilkan pratinjau HPP per opsi tunggal secara terpisah, belum simulasi kombinasi lintas grup.
- **Perbaikan yang diterapkan**:
  - `EffectiveRecipeCalculator` (`domain/BusinessCalculators.kt`): menambah `resolveDefaultSelectionMap`, `defaultOptionsForMenu`, dan `resolveUnitHpp`; mengakumulasi seluruh opsi varian terpilih lintas grup secara deterministik (`(group.sortOrder, option.sortOrder, recipe.id)`), fallback legacy konsisten hanya jika opsi tidak punya baris `menu_recipe_items` (mencegah double-count), pembulatan presisi `Double → roundToLong()`, dan penguncian `isPromoFree = true` ke `0L`.
  - `NewKasirScreen.kt`: mengoleksi seluruh flow resep/bahan/default/eksklusi dengan `collectAsStateWithLifecycle()`, mengganti state `VariantSheet` menjadi immutable `Map<Long, Set<Long>>` yang mendukung `maxSelect == 1` & `maxSelect > 1` serta inisialisasi default per grup, dan menghitung `liveVarPrice` / `liveVarHpp` langsung lewat `EffectiveRecipeCalculator.resolveUnitHpp(...)`.
  - `KasirViewModel.kt`: menambah `recipeContext` flow untuk menjaga `CartSummaryUi` selalu sinkron secara reaktif dengan perubahan resep/harga bahan/varian (item promo gratis terkunci `unitHpp = 0L`), serta menyegarkan `unitPrice`/`unitHpp` saat menambah item dengan `cartKey` sama.
  - `PosRepository.kt`: menambah `computeUnitHppFor` dan `resolveOrderItemsWithFreshHpp` di `createOrder` / `updatePaidOrExistingOrder` (termasuk pemotongan stok penuh untuk item `isPromoFree` meski HPP `0L`), serta memperbarui `recalculateMenuCostEstimate` / `recalculateAllMenuCostEstimates` agar `menu_items.costEstimate` memakai kombinasi opsi default seluruh grup varian.
  - `CatalogAndStockScreens.kt` (`MenuResepScreen`): menyimpan `costEstimate` dari kombinasi opsi default, menambahkan tombol chip `Default` per opsi varian, dan mengganti pratinjau opsi tunggal dengan panel interaktif **Simulasi Kombinasi Varian** (1 baris chip per grup, live `Harga Jual`, `Est. HPP / cup`, `Margin Rp (%)`, dan ringkasan kombinasi aktif).

### A. Resep Default Cup & Mode Override HPP
- `DefaultRecipeItemEntity` & `MenuDefaultRecipeExclusionEntity` dikelola lewat `DefaultCupSheet.kt` (dapat dibuka dari `MenuResepScreen` maupun `StokScreen`).
- `EffectiveRecipeCalculator` di `BusinessCalculators.kt` menggabungkan resep default aktif (dikurangi eksklusi menu), override dasar (`variantOptionId == null`), dan override/tambah varian (`RecipeOverrideMode.OVERRIDE` / `ADD`), tanpa double-count.
- `MenuResepScreen` menampilkan pill mode override, **Simulasi Kombinasi Varian** interaktif, dan peringatan hapus bahan bila masih dipakai oleh resep default atau menu.

### B. Edit / Batalkan / Hapus Permanen Pesanan & Koreksi Saldo Kas
- `EditingOrderState` di `PosUiModels.kt` & `KasirViewModel` memungkinkan edit pesanan dari `PesananScreen` langsung ke tab `KASIR` (`onEditOrderGoKasir`), lengkap dengan banner peringatan jika hari sudah ditutup (`isDayClosed`), rekalkulasi HPP aktual via `computeUnitHppFor`, serta pemulihan/pengurangan stok bersih (`restoreOrderStockFromNetMovements` / `deductOrderStock`).
- `PesananScreen` menyediakan pembatalan dengan alasan (`cancelOrderWithReason`) dan hapus permanen dengan konfirmasi ganda (`deleteOrderPermanently`).
- `CashBalanceCalculator` di `BusinessCalculators.kt` menghitung saldo `Uang Kas` & `Uang QRIS` (konvensi: `KELUAR` mengurang `-amount`, tipe lain termasuk `KOREKSI_SALDO` bertanda menambah `+amount`).
- `KasScreen` menampilkan tombol **Koreksi Saldo** untuk `Uang Kas` & `Uang QRIS`, badge terkunci + pintasan **Buka Tutup Kasir** untuk entri otomatis (`isLockedAutoEntry`), serta sheet edit/hapus untuk entri manual.

### C. Grafik Laporan Detail (`DetailedReportChart`)
- `ReportChartAggregator` di `BusinessCalculators.kt` membentuk `ReportChartData` dengan ekspansi otomatis bucket per jam (termasuk jam `DIBATALKAN` untuk rentang label sumbu X, namun mengecualikan `DIBATALKAN` dari nilai omzet/cup/HPP), pemisahan tunai/QRIS (`SPLIT`), serta delta persentase periode sebelumnya (`null` jika periode sebelumnya `0`).
- `DetailedReportChartCard` (`ui/components/DetailedReportChart.kt`) menggantikan `SimpleRevenueBarChart` pada `NewLaporanScreen` (ringkasan mingguan tetap memakai `SimpleRevenueBarChart`).

### D. Fitur `v2.0.2` yang Tetap Utuh
- Dual mode suara QRIS (`VoicePackEngine` + `QrisChimeSynthesizer` + `LocalTtsEngine` opsional) dan `CustomChimeStore` lokal HP.
- 5 Container Transform (`SharedTransitionLayout` / `sharedContainerBounds`), `RenderEffect` terpisah hanya pada `Modifier.liquidGlassBackdrop(...)`, dan `DisplayRefreshRateController`.
- `QrisDisplay` 100% hitam `#000000` di atas putih opaque `#FFFFFF`.

## 8. Deviasi & Catatan Terbuka (Jujur)

- **Signing Release**: Karena `keystore.properties` dan keystore produksi (`*.jks`) belum tersedia di workspace, APK rilis `v2.0.8` ditandatangani memakai fallback `debugConfig` (`debug.keystore`, `SHA-1: cefd263b27c9646223505a49842e398bcc216392`). Ganti dengan keystore rilis sebelum upload ke Play Store (dan daftarkan SHA-1 keystore produksi di Firebase).
- **Firebase Cloud Backup**: Sudah diprovisikan dan aktif di `gen-lang-client-0436417891` (`ai-studio-android-nescoffe-c8752eb6-1310-4b5c-9149-cf424a3b6af2`) dengan `firestore.rules` sudah di-deploy. `node` tidak tersedia pada `PATH` di container sehingga `firestore.test.js` belum dijalankan terhadap emulator lokal.
- **Pengecualian Backup & Auto-Backup (Lokal-only)**: `nescoffee_secure_keys.xml` (Gemini API key pribadi) dikecualikan di `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`, serta `BackupPayload`. File audio biner lokal (`filesDir/custom_chimes/` dan `filesDir/voice_packs/`) juga sengaja tidak diunggah ke Cloud Backup.
