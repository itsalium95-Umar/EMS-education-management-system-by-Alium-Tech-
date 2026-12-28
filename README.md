# EMS — Education Management System

<p align="left">
  <img src="android/playstore_icon_512.png" alt="EMS Logo" width="84" />
</p>

## Download Android APK (Direct GitHub Release)

Every push to `main` / `master` automatically compiles and attaches an installable Android APK (`EMS-Debug.apk`) via GitHub Actions:

- **Latest Direct APK Download:** [`EMS-Debug.apk` (Latest Release Asset)](../../releases/download/latest-debug-apk/EMS-Debug.apk)
- **All Releases Page:** [Open GitHub Releases](../../releases)
- **Workflow Build Logs & Backup Artifacts:** [Open GitHub Actions → Build EMS Android APK](../../actions)

> **Installing on Android:** After downloading `EMS-Debug.apk`, tap the file in your browser or File Manager. If Android prompts to allow installation from that browser/file manager, enable it only for that trusted app (Play Protect may prompt because Debug APKs are unsigned for Play Store distribution; disable the permission again afterward if desired).

---

**EMS (Education Management System)** is a **100% offline-first**, zero-demo-data school & academy management application designed with a **Pure Crystal-Clear Liquid Glass UI** (zero backdrop blur / `RenderEffect` for maximum battery efficiency and crisp readability).

The repository includes:
- **Native Android App (`/android`)**: Built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room Database (v2 with automatic `MIGRATION_1_2`)**, **DataStore Preferences**, **WorkManager**, and native **Android `PdfDocument`**.
- **Offline Web / PWA Companion (`/src`, `/public`)**: Installable React + Vite + TypeScript + IndexedDB PWA mirroring all core EMS workflows.
- **Automated APK CI/CD (`/.github/workflows/android.yml`)**: Automatically runs unit tests, builds `EMS-Debug.apk`, runs Android Lint, and publishes downloadable GitHub Releases.

---

## Core Design Principles

- **Zero Demo Data:** Starts completely clean with empty states so your institute records are 100% real from day one.
- **100% Offline Operation:** All students, fees, staff, payroll, attendance, schedules, subjects, and report cards are stored locally on-device (Room SQLite on Android, IndexedDB on Web/PWA).
- **Pure Crystal-Clear Liquid Glass (No Blur):** Translucent fills with `0.8dp` specular borders and clean elevation across **4 live skins** saved persistently:
  1. **Pure AMOLED Black** (`#000000`)
  2. **Deep Navy Academic**
  3. **Arctic Daylight** (Light theme)
  4. **Emerald Slate**
- **Clean Header & 5-Tab Floating Dock:** Top header displays the minimalist EMS crest logo (or custom uploaded institute logo), name, tagline, and Notification Bell. Bottom dock provides `Home`, `Students`, `Staff`, `Academics`, and `Settings`.

---

## Implemented Modules & Features

1. **Home Dashboard**
   - Live KPI cards: Total Students, Today's Attendance %, Monthly Fees Collected, and Total Staff.
   - Spacious 2-column Quick Actions grid (`Add Student`, `Attendance`, `Collect Fee`, `Report Card`, `Add Staff`, `Date Sheet`).

2. **Dual Education System & Subjects Manager**
   - Live toggle between **PACTA (KG / Prep – 12th)** (including 9th/10th Science/Arts and 11th/12th FSc Pre-Medical, FSc Pre-Engineering, ICS, FA/Arts, ICom) and **Cambridge O-Level / A-Level** (`O-Level Year 1–3`, `AS-Level`, `A2-Level`).
   - **Subjects Manager** inside `Academics`: Add/Edit/Delete subjects by System, Class/Level, Group, and Max Marks. Subjects automatically populate Paper/Test forms and Report Card mark entry.

3. **Complete Paper / Test Management System**
   - Schedule papers & tests with **Exam Category** (`Weekly Test`, `Monthly Test`, `Mid-Term`, `Final Term`, `Pre-Board`), Subject picker auto-filling Max/Pass Marks, Date, Time, Duration, Room/Hall, Passing Marks, Syllabus/Chapters, and Live Status (`Scheduled`, `Completed`, `Postponed`).
   - Filter across **This Class** or **All Classes**, search by subject/title/syllabus, and filter by status.
   - **Direct Test Marks Entry & Result Sheet A4 PDF:** Enter marks for enrolled students right from any paper card, auto-compute Pass/Fail & Grades, save directly to student Report Cards, and export/share a **Test Result Sheet A4 PDF** or WhatsApp summary.
   - Export multi-page **Exam Date Sheet A4 PDF** and share schedules on WhatsApp.

4. **Students Management & Parent Contact**
   - Photo picker/preview, Name, Roll No, System, Class/Group, Monthly Fee, Guardian Name, Phone, and Address.
   - Real-time search and system filters (`All`, `PACTA`, `O/A Level`).
   - One-tap **Direct Call** (`tel:`) and **WhatsApp** (`https://wa.me/`) actions on every student card.

5. **Student Full Record A4 PDF**
   - Generates a formatted A4 PDF containing institute branding/logo, student photo, personal details, attendance summary, fee payment history, and exam report cards — ready for preview, print, or WhatsApp share.

6. **Fee Collection & Ledger**
   - Expected vs. Collected vs. Defaulters summary for the current month.
   - Fee payment modal supporting `Cash`, `Easypaisa`, `JazzCash`, and `Bank` with automatic A4 **Official Fee Receipt PDF** generation & sharing.

7. **Staff & Payroll Management**
   - Add/Edit/Delete staff members with designation, subject, phone, and monthly salary.
   - Monthly `Paid` / `Pending` toggle per staff member plus one-tap `Call`.

8. **Attendance & Report Cards**
   - **Attendance Calendar:** 7-column monthly day picker + daily `P` (Present), `A` (Absent), `L` (Late) chips.
   - **Report Card Builder:** Dynamically loads subjects for the selected student's class/group, computes totals, percentage, grade (`A+` to `F`), and remarks, saves to Room, and generates a shareable **Academic Report Card A4 PDF**.

9. **Offline Notification Center & Reminders**
   - Background `WorkManager` (`EmsNotificationWorker`) checks pending monthly fees, today/tomorrow exam papers, unmarked daily attendance, and pending staff payroll based on user-configurable toggles.

10. **Offline JSON Backup, Restore & Safe Reset**
    - Export all Room tables and settings to a portable `.json` file (`CreateDocument`), restore from `.json` (`OpenDocument`), or safely wipe all local records with confirmation.

---

## Technology Stack

### Native Android (`/android`)
- **Language:** Kotlin `2.0.21`
- **UI:** Jetpack Compose (`compose-bom:2024.10.01`) + Material 3 + Material Icons Extended
- **Architecture:** Single-Activity MVVM (`MainActivity` + `EmsViewModel` + `StateFlow`)
- **Local Persistence:** Room (`2.6.1` with KSP `2.0.21-1.0.26`) + Jetpack DataStore Preferences (`1.1.1`)
- **Background Alerts:** WorkManager (`2.10.0`)
- **Media & PDF:** Coil Compose (`2.7.0`), Android `PdfDocument` + `FileProvider`
- **SDK Config:** `minSdk = 26`, `compileSdk = 35`, `targetSdk = 35`, Java 17, Gradle `8.9`, AGP `8.7.2`

### Web / PWA Companion (`/src`)
- React 19, TypeScript, Vite 8, Tailwind CSS v4, `vite-plugin-pwa`, `jspdf`, `lucide-react`, IndexedDB + `localStorage`

---

## Building Locally

### Native Android APK
```bash
cd android
./gradlew testDebugUnitTest assembleDebug --no-daemon
```
Output APK path:
`android/app/build/outputs/apk/debug/app-debug.apk`

> **Signed Release APK on GitHub:** Add repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`, then trigger the workflow manually (`workflow_dispatch`) or push a `v*` tag to attach `EMS-Release.apk` automatically.

### Web / PWA Development
```bash
npm install
npm run dev
npm run build
```
