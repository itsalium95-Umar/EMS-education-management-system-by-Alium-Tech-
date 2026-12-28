# EMS — Education Management System

**EMS (Education Management System)** is a **100% offline-first**, zero-demo-data school & academy management application designed with a **Pure Crystal-Clear Liquid Glass UI** (zero backdrop blur / `RenderEffect` for maximum battery efficiency and crisp readability).

The repository includes:
- **Native Android App (`/android`)**: Built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room Database**, **DataStore Preferences**, **WorkManager**, and native **Android `PdfDocument`**.
- **Offline Web / PWA Companion (`/src`, `/public`)**: Installable React + Vite + TypeScript + IndexedDB PWA mirroring all core EMS workflows.
- **Automated APK CI/CD (`/.github/workflows/android.yml`)**: Automatically runs unit tests, builds `app-debug.apk`, runs Android Lint, and supports signed release APKs & GitHub Releases.

---

## Core Design Principles

- **Zero Demo Data:** Starts completely clean with empty states so your institute records are 100% real from day one.
- **100% Offline Operation:** All students, fees, staff, payroll, attendance, schedules, subjects, and report cards are stored locally on-device (Room SQLite on Android, IndexedDB on Web/PWA).
- **Pure Crystal-Clear Liquid Glass (No Blur):** Translucent fills with `0.8dp` specular borders and clean elevation across **4 live skins** saved persistently:
  1. **Pure AMOLED Black** (`#000000`)
  2. **Deep Navy Academic**
  3. **Arctic Daylight** (Light theme)
  4. **Emerald Slate**
- **Clean Header & 5-Tab Floating Dock:** Top header shows institute logo, name, tagline, and Notification Bell. Bottom dock provides `Home`, `Students`, `Staff`, `Academics`, and `Settings`.

---

## Implemented Modules & Features

1. **Home Dashboard**
   - Live KPI cards: Total Students, Today's Attendance %, Monthly Fees Collected, and Total Staff.
   - Spacious 2-column Quick Actions grid (`Add Student`, `Attendance`, `Collect Fee`, `Report Card`, `Add Staff`, `Date Sheet`).

2. **Dual Education System & Subjects Manager**
   - Live toggle between **PACTA (KG / Prep – 12th)** (including 9th/10th Science/Arts and 11th/12th FSc Pre-Medical, FSc Pre-Engineering, ICS, FA/Arts, ICom) and **Cambridge O-Level / A-Level** (`O-Level Year 1–3`, `AS-Level`, `A2-Level`).
   - **Subjects Manager** inside `Academics`: Add/Delete subjects by System, Class/Level, Group, and Max Marks. Subjects automatically populate Report Card mark entry and Date Sheets.

3. **Students Management & Parent Contact**
   - Photo picker/preview, Name, Roll No, System, Class/Group, Monthly Fee, Guardian Name, Phone, and Address.
   - Real-time search and system filters (`All`, `PACTA`, `O/A Level`).
   - One-tap **Direct Call** (`tel:`) and **WhatsApp** (`https://wa.me/`) actions on every student card.

4. **Student Full Record A4 PDF**
   - Generates a formatted A4 PDF (`EmsPdfGenerator`) containing institute branding/logo, student photo, personal details, attendance summary, fee payment history, and exam report cards — ready for preview, print, or WhatsApp share.

5. **Fee Collection & Ledger**
   - Expected vs. Collected vs. Defaulters summary for the current month.
   - Fee payment modal supporting `Cash`, `Easypaisa`, `JazzCash`, and `Bank` with automatic A4 **Official Fee Receipt PDF** generation & sharing.

6. **Staff & Payroll Management**
   - Add/Edit/Delete staff members with designation, subject, phone, and monthly salary.
   - Monthly `Paid` / `Pending` toggle per staff member plus one-tap `Call`.

7. **Academics Hub**
   - **Paper / Test Schedule:** Manage exam schedules per class/group and export **Exam Date Sheet A4 PDF**.
   - **Attendance Calendar:** 7-column monthly day picker + daily `P` (Present), `A` (Absent), `L` (Late) chips.
   - **Report Card Builder:** Dynamically loads subjects for the selected student's class/group, computes totals, percentage, grade (`A+` to `F`), and remarks, saves to Room, and generates a shareable **Academic Report Card A4 PDF**.

8. **Offline Notification Center & Reminders**
   - Background `WorkManager` (`EmsNotificationWorker`) checks pending monthly fees, today/tomorrow exam papers, unmarked daily attendance, and pending staff payroll based on user-configurable toggles.

9. **Offline JSON Backup, Restore & Safe Reset**
   - Export all Room tables and settings to a portable `.json` file (`CreateDocument`), restore from `.json` (`OpenDocument`), or safely wipe all local records with confirmation.

10. **Dedicated Settings Screen**
    - Switch between the 4 Liquid Glass skins, customize Institute Logo/Branding/Contact, set default Education System, jump to Subjects Manager, toggle notification preferences, and manage backups.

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

## Building the Android APK

### Automated via GitHub Actions (Recommended)
1. Sync/push this repository to GitHub.
2. Open your repository on GitHub → **Actions** → **Build EMS Android APK**.
3. Once the workflow completes:
   - Download **`EMS-Debug-APK`** (`app-debug.apk`) from **Artifacts**.
   - Optional Release APK: Add repository secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`, then trigger the workflow manually (`workflow_dispatch`) or push a `v*` tag to generate **`EMS-Release-APK`** and a GitHub Release.

### Local Gradle Build
```bash
cd android
./gradlew testDebugUnitTest assembleDebug --no-daemon
```
Output APK path:
`android/app/build/outputs/apk/debug/app-debug.apk`

### Web / PWA Development
```bash
npm install
npm run dev
npm run build
```
