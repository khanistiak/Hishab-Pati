<div align="center">
  <img src="app/src/main/res/drawable/ic_app_logo.png" alt="Hishab Pati Logo" width="108" />
  <h1>Hishab Pati (হিসাব পাতি)</h1>
  <p><strong>Your Money, Your Control.</strong></p>
  <p>A modern, offline-first personal finance &amp; expense tracker built natively for Android with Jetpack Compose—tailored for Bangladesh and beyond.</p>

  <p>
    <a href="https://github.com/khanistiak/Hishab-Pati/releases/latest">
      <img src="https://img.shields.io/github/v/release/khanistiak/Hishab-Pati?style=for-the-badge&color=0284C7&label=Latest%20Release" alt="Latest Release" />
    </a>
    <a href="https://github.com/khanistiak/Hishab-Pati/releases">
      <img src="https://img.shields.io/github/downloads/khanistiak/Hishab-Pati/total?style=for-the-badge&color=10B981" alt="Downloads" />
    </a>
    <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
    <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin &amp; Jetpack Compose" />
  </p>
</div>

<br />

<table>
  <tr>
    <th align="center">🧱 Offline-First Core</th>
    <th align="center">🔔 Smart FCM Updates</th>
    <th align="center">📱 Dynamic Widgets</th>
    <th align="center">🇧🇩 Local + Global</th>
  </tr>
  <tr>
    <td align="center">Room + WorkManager + optional Cloud Sync</td>
    <td align="center"><code>/releases</code> fallback, cache bypass &amp; direct dialog</td>
    <td align="center">Resizable widgets, liquid glass pills &amp; Bento cards</td>
    <td align="center">61 Banks, 13 MFS, BDT, USD, <b>OMR</b> &amp; EN/BN</td>
  </tr>
</table>

---

## ✨ Overview

**Hishab Pati** is a privacy-focused, offline-first personal finance management app designed to organize daily transactions, monitor spending, and manage accounts, budgets, savings goals, and debts in one place. Built natively with **Kotlin** and **Jetpack Compose**, it pairs a calm frosted-glass interface with localized banking directories—including **61 local banks** and **13 Mobile Financial Services (MFS)** providers—while keeping your financial records stored privately on your device with optional Google Cloud sync.

---

## 🆕 Recent Updates (`v2.9.2` &amp; `v2.9.1`)

<details open>
  <summary><strong>📦 Expand / Collapse Latest Release Highlights (v2.9.2 • Build 292)</strong></summary>
  <br />

  <table>
    <tr>
      <td><strong>🔄 In-App Updates &amp; Push Notifications</strong></td>
      <td>
        <ul>
          <li><strong>Reliable Release Detection:</strong> Added <code>/releases</code> fallback when <code>/releases/latest</code> is stale or delayed, normalized <code>v</code>/<code>V</code> tags for semantic version comparison (<code>major.minor.patch</code>), bypassed stale HTTP caches on manual checks, and improved <code>.apk</code> asset matching.</li>
          <li><strong>Clearer Errors &amp; Proven Installer Flow:</strong> Surfaces explicit error states on network, HTTP, or parsing failures instead of falsely reporting <em>Up to date</em>, while keeping the in-app APK download and installation flow (<code>FileProvider</code>, <code>ACTION_MANAGE_UNKNOWN_APP_SOURCES</code>, <code>PackageInstaller</code>) intact.</li>
          <li><strong>FCM Update Routing:</strong> Registered the <code>app_updates_channel</code> notification channel and wired <code>app_updates</code> push notification taps (<code>type == "app_update"</code>, <code>version_tag</code>) directly to open the update prompt without interrupting active downloads or installs.</li>
        </ul>
      </td>
    </tr>
    <tr>
      <td><strong>💰 Budgets &amp; Loan Repayment</strong></td>
      <td>
        <ul>
          <li><strong>Strict Category &amp; Subcategory Isolation:</strong> Scoped subcategory budgets calculate usage strictly from matching subcategory expenses without mixing unrelated parent uncategorized spending, while keeping parent breakdowns and uncategorized handling accurate.</li>
          <li><strong>Loan Repayment Budget Assignment:</strong> Assign and display budgets on repayment/collection entries with single-budget selection, untick/override support, and clean exclusion from non-repayment flows like <em>Borrow More</em>.</li>
        </ul>
      </td>
    </tr>
    <tr>
      <td><strong>💾 Backup, Restore &amp; Settings</strong></td>
      <td>
        <ul>
          <li><strong>JSON &amp; Cloud Reliability:</strong> Preserves transaction date ranges, custom category sort order, custom category icons/colors, and extended settings across backup/restore flows alongside Google backup/restore improvements.</li>
          <li><strong>Settings Enforcement:</strong> Aligned <em>Enable Subcategories</em>, <em>Auto-Open Amount Keypad</em>, screen lock, and notification behavior with their toggle states across screens.</li>
        </ul>
      </td>
    </tr>
    <tr>
      <td><strong>📱 Widgets, Currencies &amp; UI Polish</strong></td>
      <td>
        <ul>
          <li><strong>Dynamic Home Screen Widgets:</strong> Added dynamic transaction count scaling on resize, whole-number currency formatting without extra <code>+</code>/<code>-</code> signs on monthly summaries, dynamic eye-icon placement next to the title, and see-through liquid glass styling on <em>Income</em>/<em>Expense</em> pills and the <code>+</code> button.</li>
          <li><strong>Omani Rial &amp; Bento Refinement:</strong> Added <strong>Omani Rial (<code>OMR</code>)</strong> support, refined billing cycle month chips with smart overdue calculation, tightened billing cycle spacing, and unified Bento card styling across screens.</li>
        </ul>
      </td>
    </tr>
  </table>
</details>

---

## 🌟 What Makes Hishab Pati Unique?

- 🇧🇩 **Built-in Bangladesh Financial Ecosystem:** Pre-loaded directory of **61 Local Banks** and **13 MFS Providers** (*bKash, Nagad, Rocket, Upay, MYCash, Islami Bank mCash, TAP,* and more) complete with authentic brand badges and virtual card previews.
- 🌐 **Full Bilingual Experience (English &amp; বাংলা):** Switch seamlessly between **English** and **বাংলা (Bangla)** directly inside the app.
- 🔒 **Offline-First &amp; Private by Default:** Powered by local Room storage so the app works 100% offline with zero mandatory sign-up—plus optional **Google Sign-In &amp; Firebase Cloud Sync** for multi-device backup.
- 🎙️ **3-in-1 Smart Transaction Entry:** Log transactions effortlessly using the **built-in Calculator Keypad**, **Voice-to-Transaction input**, or **Receipt OCR camera scanning**.
- 🧰 **All-in-One Financial Toolkit:** Dedicated built-in utilities for **Currency Conversion** (including `BDT ৳`, `USD $`, and `OMR`), **Net Worth tracking**, **Monthly Recaps**, **Spending Comparisons**, **Income Tracking**, and a **Financial Calendar**.
- 🔄 **Direct GitHub In-App Updates &amp; FCM Alerts:** Receive push notifications on `app_updates` and check for or install the latest APK releases straight from GitHub without leaving the app.

---

## 🚀 Key Features

### 💳 Multi-Wallet &amp; Card Management
- **4 Account Types:** Manage **Debit Cards**, **Credit Cards** (with outstanding balance &amp; billing cycle tracking), **Cash**, and **MFS Wallets** in one unified view.
- **Interactive Virtual Card Previews:** Real-time card styling with custom color themes (*Sapphire Blue*, midnight slate, emerald, crimson, and more), card network badges (*Visa, Mastercard, American Express, UnionPay*), account subtypes (*Salary, Savings, Current*), and last-4-digit identifiers.
- **Smart Balance Inclusion:** Toggle *"Include in Total Balance"* per wallet to separate savings accounts or credit limits from everyday spending money.

### ⚡ Fast &amp; Frictionless Transaction Logging
- **Expense, Income &amp; Transfers:** Dedicated tabs for logging expenses, recording income, and transferring funds between accounts without distorting spending analytics.
- **Built-In Calculator Keypad:** Calculate split bills or multiple items directly inside the amount input (with an optional auto-open keypad toggle).
- **Voice &amp; Receipt OCR:** Speak a transaction naturally or snap a photo of a receipt to auto-extract amounts and merchant details.
- **Categories &amp; Subcategories:** Clean spending categories and subcategories with strict budget isolation and toggleable subcategory granularity.
- **Searchable Activity Feed:** Instantly search transactions by keyword, sort chronologically or by amount, and apply multi-criteria filters.

### 🎯 Planning, Budgets, Goals &amp; Debts
- **Savings Goals:** Create targeted savings goals with automated monthly contribution breakdowns (*"Save for something that matters"*).
- **Loans &amp; Debt Ledger (Dena-Paona):** Track money lent and borrowed with active balance tracking, repayment logs, and repayment budget assignment.
- **Monthly Budgets &amp; Billing Cycles:** Configure monthly spending limits and billing cycles with smart overdue tracking, category/subcategory isolation, and real-time progress dashboards.
- **Built-In Financial Tools:**
  - **Converter:** Instant currency conversion (`BDT ৳` ↔ `USD $`, `OMR`, and global currencies)
  - **Net Worth:** Unified asset-minus-liability tracking across all accounts
  - **Monthly Recap:** Month-end financial summary and highlights
  - **Spending Comparison:** Compare spending patterns across time periods
  - **Income Tracker:** Dedicated view for tracking income streams
  - **Calendar:** Day-by-day visual timeline of transactions and upcoming schedules

### 📊 Financial Insights &amp; Analytics
- **Flexible Time Periods:** Analyze finances across **Daily**, **This Week**, **This Month**, **Last Month**, or custom date ranges.
- **Interactive Charts &amp; Breakdowns:** Track **Spending Trends** (daily average &amp; peak spending), **Ranked Category Breakdowns**, and **Income vs. Expense Cash Flow Comparisons**.
- **One-Tap Report Export:** Export filtered financial reports directly from the Insights dashboard.

### 🛡️ Backup, Security &amp; Customization
- **Local &amp; Cloud Backups:** Export and restore full **JSON** or **CSV** files locally—preserving date ranges, custom category ordering, category icons/colors, and extended settings—save or share sample templates, or schedule **Daily / Weekly automatic cloud backups** with multi-device sync.
- **Device Screen Lock:** Require your device's biometric or PIN screen lock to open the app.
- **Customizable Home, Widgets &amp; Themes:** Reorder or toggle sections on your Home dashboard, resize home screen widgets with liquid glass pills and clean currency formatting, switch themes (*Sky Cyan*, light/dark modes), set your preferred start of week, and toggle tactile haptic feedback.

---

## 🎨 Design Language

Hishab Pati is built around a calm, modern **Frosted Glass, Bento &amp; Soft Pastel Gradient** design system:
- **Airy Pastel Canvas &amp; Bento Cards:** Gentle sky-cyan to soft-lavender ambient gradients paired with elevated, rounded cards (`24.dp` corners) and unified Bento surfaces for clear visual hierarchy.
- **Floating Frosted Navigation &amp; Glass Pills:** A translucent pill-shaped bottom navigation bar (*Home, Activity, Plan, Insights*) paired with a floating `+` quick-action button and liquid glass widget controls.
- **Tactile Micro-Interactions:** Smooth transitions, live interactive card previews, and subtle haptic feedback across interactions.

---

## 📥 Installation

1. Go to the [**Releases**](https://github.com/khanistiak/Hishab-Pati/releases/latest) page.
2. Download the latest **`Hishab.Pati.vX.X.X.apk`** (or `HishabPati-vX.X.X.apk`) file under **Assets**.
3. Open the APK on your Android device (allow *"Install from unknown sources"* if prompted).
4. Start tracking offline immediately—or sign in with Google to enable cloud backup and sync. *(Once on **v2.9.2** or later, future updates can also be checked, notified via FCM, and installed directly inside the app.)*

---

## 🛠️ Tech Stack &amp; Architecture

<details>
  <summary><strong>📐 View Full Architecture &amp; Stack</strong></summary>
  <br />

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose (Material 3 + Custom Frosted Glass &amp; Bento components) &amp; Glance Widgets
- **Architecture:** MVVM + Repository Pattern (`StateFlow` &amp; Kotlin Coroutines)
- **Local Persistence:** Room Database + DataStore Preferences
- **Cloud &amp; Push Messaging:** Firebase Authentication (Google Sign-In), Cloud Firestore &amp; Firebase Cloud Messaging (`app_updates`)
- **Smart Input:** Google ML Kit (Receipt OCR) &amp; Android SpeechRecognizer (Voice Entry)
- **Background Processing:** Android WorkManager (Scheduled Auto-Backups &amp; Reminders)
- **Testing:** JUnit, Robolectric &amp; Firebase Emulator Suite

</details>

---

## 👨‍💻 Developer

Developed with ❤️ in Bangladesh by **Khan Istiak Shahabuddin**

- GitHub: [@khanistiak](https://github.com/khanistiak)
