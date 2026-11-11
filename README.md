# Daraja (درجة) — Modern Student Client for PROGRES / WebEtu (MESRS)

> **Disclaimer:** **Unofficial app, not affiliated with MESRS** (تطبيق غير رسمي، غير تابع لوزارة التعليم العالي والبحث العلمي).
> Daraja connects directly from your phone to the official Algerian higher-education portal (`https://progres.mesrs.dz/api` and `https://quittance.mesrs.dz/api`). Your password is **never stored**; only the session token returned by the official portal is encrypted inside Android Keystore.

---

## 1. How to Build and Install the Android APK on Your Phone (Step-by-Step for Non-Programmers)

> **Why test on your real Android phone?**
> The official Algerian higher-education portal (`https://progres.mesrs.dz`) blocks browser CORS requests and frequently drops or blocks connections coming from non-Algerian cloud preview servers. Installing the APK on your Android phone sends requests directly from your device's native network stack to `progres.mesrs.dz`.

### Method A: Download the Ready-to-Install APK Directly from Google AI Studio (Easiest — No Tools Needed)
1. Look at the top-right corner of the **Google AI Studio** screen.
2. Click the **Settings / Export (Gear or Download)** icon.
3. Click **Download APK** (or **Build APK**).
4. Send the downloaded `.apk` file to your Android phone (via WhatsApp, Telegram, Google Drive, or USB cable).
5. Tap the `.apk` file on your phone and tap **Install** (if prompted, allow *Install unknown apps* once).

### Method B: Build the APK from the Project ZIP (Android Studio or Capacitor)
If you exported the project ZIP to your computer:
1. **Install Required Free Software**:
   - Download and install **[Android Studio](https://developer.android.com/studio)** (includes the Android SDK and Java).
   - *(If building a Capacitor web bundle)* Download and install **[Node.js LTS](https://nodejs.org/)**.
2. **Unzip the Project**:
   - Right-click the downloaded `.zip` file and choose **Extract All**.
3. **If Using Capacitor CLI (Web + Native Bridge)**:
   - Open a terminal in the extracted folder and run:
     ```bash
     npm install
     npm run build
     npx cap sync android
     npx cap open android
     ```
4. **Generate the APK in Android Studio**:
   - Open **Android Studio** → click **Open** → select the extracted project folder.
   - Wait 1–2 minutes for the bottom status bar (*Gradle Sync*) to finish.
   - In the top menu bar, click **Build** → **Generate App Bundles or APKs** → **Generate APKs**.
   - When the bottom-right notification says **APK(s) generated successfully**, click **Locate**.
   - Copy `app/build/outputs/apk/debug/app-debug.apk` to your phone and tap it to install.

---

## 2. Verified PROGRES Server Contract (`github.com/AliAkrem/progres`)

Both the TypeScript contract (`src/api/endpoints.ts`, `src/api/schemas.ts`) and the native Android runtime (`app/src/main/java/com/example/api/Endpoints.kt`, `Schemas.kt`, `ProgresSchemaValidator.kt`) strictly implement the exact endpoints, headers, and JSON fields found in the attached open-source Flutter reference client:

- **Main Base URL**: `https://progres.mesrs.dz/api`
- **Discharge (Quittance) Base URL**: `https://quittance.mesrs.dz/api`
- **Headers**:
  - `Content-Type: application/json`
  - `authorization: <token>` *(raw token string returned by `/authentication/v1/`, without a `Bearer ` prefix)*

### Verified Endpoints
| Feature | HTTP Method & Path | Reference File in Attached ZIP |
|---|---|---|
| Authentication | `POST /authentication/v1/` (`{"username","password"}`) | `lib/features/auth/data/repositories/auth_repository_impl.dart` |
| Student Basic Info | `GET /infos/bac/{uuid}/individu` | `lib/features/profile/data/repositories/student_repository_impl.dart` |
| Student Enrollments | `GET /infos/bac/{uuid}/dias` | `lib/features/enrollment/data/repositories/enrollment_repository_impl.dart` |
| Current Academic Year | `GET /infos/AnneeAcademiqueEncours` | `lib/features/profile/data/repositories/student_repository_impl.dart` |
| Student Detailed Info | `GET /infos/bac/{uuid}/anneeAcademique/{academicYearId}/dia` | `lib/features/profile/data/repositories/student_repository_impl.dart` |
| Student Profile Photo | `GET /infos/image/{uuid}` | `lib/features/profile/data/repositories/student_repository_impl.dart` |
| Institution Logo | `GET /infos/logoEtablissement/{etablissementId}` | `lib/features/profile/data/repositories/student_repository_impl.dart` |
| Academic Periods | `GET /infos/niveau/{niveauId}/periodes` | `lib/features/profile/data/repositories/student_repository_impl.dart` |
| Exam Grades | `GET /infos/planningSession/dia/{cardId}/noteExamens` | `lib/features/academics/data/repository/academics_repository_impl.dart` |
| Continuous Assessment (TD/TP/PRJ) | `GET /infos/controleContinue/dia/{cardId}/notesCC` | `lib/features/academics/data/repository/academics_repository_impl.dart` |
| Semester Transcripts (Bilans) | `GET /infos/bac/{uuid}/dias/{enrollmentId}/periode/bilans` | `lib/features/transcript/data/repositories/transcript_repository_impl.dart` |
| Annual Summary & Decision | `GET /infos/bac/{uuid}/dia/{enrollmentId}/annuel/bilan` | `lib/features/transcript/data/repositories/transcript_repository_impl.dart` |
| Official Subject Coefficients | `GET /infos/offreFormation/{ofId}/niveau/{niveauId}/Coefficients` | `lib/features/subject/data/repositories/subject_repository_impl.dart` |
| Pedagogical Groups & Sections | `GET /infos/dia/{cardId}/groups` | `lib/features/groups/data/repository/group_repository_impl.dart` |
| Weekly Class Timetable | `GET /infos/seanceEmploi/inscription/{enrollmentId}` | `lib/features/timeline/data/repositories/timeline_repository_impl.dart` |
| Academic Debts | `GET /infos/dettes/{uuid}` | `lib/features/debts/data/repositories/debts_repository_impl.dart` |
| Academic Discharge (Quitus) | `GET https://quittance.mesrs.dz/api/{uuid}/qitus` | `lib/features/discharge/data/repository/discharge_repository_impl.dart` |

---

## 3. Unverified Items (Not Present in Attached Source Code)

Per Section 1 (*"If something cannot be found in the files, do NOT guess: leave it undefined, throw a typed `NotConfiguredError`, and list it in the README under 'Unverified'"*):

1. **`transcriptPdfDownload` (`undefined` / throws `NotConfiguredError`)**:
   - The attached `progres-master` repository fetches transcripts exclusively as structured JSON via `/infos/bac/{uuid}/dias/{enrollmentId}/periode/bilans` and `/infos/bac/{uuid}/dia/{enrollmentId}/annuel/bilan`. No PDF binary/download endpoint exists in the attached codebase.
2. **`examScheduleTimetable` (`undefined` / throws `NotConfiguredError`)**:
   - While `progres-master` includes a screenshot named `screenshot/exams.jpg`, its `lib/features/` source code only implements `/infos/planningSession/dia/{cardId}/noteExamens` (exam grades & appeal dates) and `/infos/seanceEmploi/inscription/{enrollmentId}` (weekly class timetable). No dedicated exam room/seat/date timetable endpoint is present in the `.dart` files.
3. **Token Refresh Endpoint**:
   - `progres-master` does not implement a refresh-token endpoint; when the token in `AuthResponse` expires (`HTTP 401/403`), the client clears the session and prompts the student to sign in again.

---

## 4. Security & Accuracy Checklist

- [x] **Verbatim Numbers Only**: Every grade, coefficient, credit, average, decision, and date is extracted as a `VerbatimNumber(rawText, numericValue)` directly from the server JSON. Nothing is rounded, recomputed, or guessed.
- [x] **Missing/Unpublished Values**: `null` grades render `"—"` and `"Not published yet"` (never `0`).
- [x] **Zero Mock Data**: No sample, fake, or hardcoded student data exists in the production code path.
- [x] **Runtime Schema Validation**: Every server response is validated at runtime (`ProgresSchemaValidator` in Kotlin and `zod` in `src/api/schemas.ts`). Any schema mismatch displays `"Couldn't read data from the server – not showing possibly wrong numbers"`.
- [x] **Official Provenance & Offline Badge**: Every data screen displays `"Official source: PROGRES"`, `"Last synced: <timestamp>"`, and a `"Stale – offline"` badge when reading from the encrypted offline cache.
- [x] **Separate Non-Official Estimate**: The optional average calculator is on a separate screen (`EstimatedAverageSubScreen`) prominently labeled `"Estimate – not official"`, computed strictly from official coefficients and published marks.
- [x] **HTTPS-Only & Host Pinning**: `android:usesCleartextTraffic="false"` in `AndroidManifest.xml`, `ConnectionSpec.MODERN_TLS` in `OkHttpClient`, and strict host allowlisting (`progres.mesrs.dz` and `quittance.mesrs.dz` only).
- [x] **AES-GCM-256 Encrypted Cache & Keystore**: Cached academic JSON is encrypted with `AES/GCM/NoPadding` (256-bit key in Android Keystore, 12-byte random IV, 128-bit authentication tag).
- [x] **App Lock, `FLAG_SECURE`, & Logout Wipe**: Screenshot blocking and app-switcher hiding via `FLAG_SECURE`, 60-second background auto-lock with PIN, exponential login backoff after failed attempts, and complete wipe of tokens, cache, and notification state on logout.
