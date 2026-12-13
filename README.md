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
    <th align="center">🔐 Keystore + Biometrics</th>
    <th align="center">📱 Dynamic Widgets</th>
    <th align="center">🇧🇩 Local + Global</th>
  </tr>
  <tr>
    <td align="center">Room + WorkManager + optional Cloud Sync</td>
    <td align="center">AES-256 GCM, Fingerprint, PIN &amp; Security Q&amp;A</td>
    <td align="center">4×2 &amp; 2×2 widgets, soft tint strip &amp; Bento depth</td>
    <td align="center">61 Banks, 13 MFS, BDT, USD, <b>OMR</b> &amp; EN/BN</td>
  </tr>
</table>

---

## ✨ Overview

**Hishab Pati** is a privacy-focused, offline-first personal finance management app designed to organize daily transactions, monitor spending, and manage accounts, budgets, savings goals, and debts in one place. Built natively with **Kotlin** and **Jetpack Compose**, it pairs a calm Bento and liquid-glass interface with localized banking directories—including **61 local banks** and **13 Mobile Financial Services (MFS)** providers—while keeping your financial records stored privately on your device with optional Google Cloud sync.

---

## 🆕 Recent Updates (`v3.1.1`)

<details open>
  <summary><strong>📦 Expand / Collapse Latest Release Highlights (v3.1.1 • Build 311)</strong></summary>
  <br />

  <table>
    <tr>
      <td><strong>🔐 App Lock, Encryption &amp; PIN Recovery</strong></td>
      <td>
        <ul>
          <li><strong>Instant Fingerprint + PIN Flow:</strong> Automatically triggers the fingerprint prompt when opening the locked app with both PIN and fingerprint enabled, while keeping direct PIN unlock ready at any time.</li>
          <li><strong>Minimal Lock Screen &amp; Numpad:</strong> Replaced faint/boxed indicators with clean dot indicators, round keypad keys, and thin minimal strokes.</li>
          <li><strong>AES-256 GCM &amp; Security Questions:</strong> Protected PIN credentials and security question answers with <strong>AES-256 GCM</strong> backed by <strong>Android Keystore</strong>, and added <strong>Forgot PIN</strong> recovery via security questions.</li>
        </ul>
      </td>
    </tr>
    <tr>
      <td><strong>🎨 Bento UI, Slide-Up Sheets &amp; Transaction Forms</strong></td>
      <td>
        <ul>
          <li><strong>Simplified Transaction Forms:</strong> Standardized sub-bento boxes across <em>Expense</em>, <em>Income</em>, and <em>Transfer</em> to match the simple, borderless feel of <em>Date</em> and <em>Transaction Name</em> while keeping single-page fit, spending/transfer nature controls, and smart back navigation intact.</li>
          <li><strong>Unified Slide-Up Sheets &amp; Home Cards:</strong> Aligned <em>Select Category</em>, <em>Assigned Budgets</em>, and <em>Select Wallet</em> sheets with active theme styling and soft 3D bento depth, tightened 3D edge shadows on cards, and removed leading icons from <em>TOTAL BALANCE</em> and <em>SPENT TODAY</em> cards so only labels and amounts display cleanly.</li>
        </ul>
      </td>
    </tr>
    <tr>
      <td><strong>📱 Widgets (`4×2` &amp; `2×2`), Currencies &amp; Updates</strong></td>
      <td>
        <ul>
          <li><strong>Soft Tint Strip &amp; `2×2` Consistency:</strong> Replaced separate boxed <em>Income</em> and <em>Expense</em> pills under <em>THIS MONTH</em> with a unified borderless soft translucent tint strip, matched top <em>Mic</em> and <code>+</code> buttons to the same soft glass/tinted aesthetic, and brought consistent styling across both <code>4×2</code> and <code>2×2</code> widgets with balanced text scaling and dynamic resizing.</li>
          <li><strong>Left-Aligned Dates &amp; Deeper Dotted Separators:</strong> Placed date and weekday on the left of widget transaction rows with a larger, deeper dotted vertical separator before title and category.</li>
          <li><strong>Reliable Updates &amp; Localization:</strong> Preserved <code>/releases</code> fallback, semantic version checks, FCM <code>app_updates</code> routing, <strong>Omani Rial (<code>OMR</code>)</strong> support, and dual-script typography (<strong>Noto Sans Bengali</strong> + <strong>Outfit</strong>).</li>
        </ul>
      </td>
    </tr>
  </table>
</details>

---

## 🌟 What Makes Hishab Pati Unique?

- 🇧🇩 **Built-in Bangladesh Financial Ecosystem:** Pre-loaded directory of **61 Local Banks** and **13 MFS Providers** (*bKash, Nagad, Rocket, Upay, MYCash, Islami Bank mCash, TAP,* and more) complete with authentic brand badges and virtual card previews.
- 🌐 **Full Bilingual &amp; Dual-Script Experience (English &amp; বাংলা):** Switch seamlessly between **English** and **বাংলা (Bangla)** with **Noto Sans Bengali** for Bengali script/numerals and **Outfit** for English/Latin text.
- 🔒 **Offline-First &amp; Private by Default:** Powered by local Room storage so the app works 100% offline with zero mandatory sign-up—plus optional **Google Sign-In &amp; Firebase Cloud Sync** for multi-device backup.
- 🛡️ **Strong App Lock Security:** Supports fingerprint + PIN unlock (with automatic fingerprint prompt on lock screen open), **AES-256 GCM** encryption via **Android Keystore**, and **Forgot PIN** recovery using security questions.
- 🎙️ **3-in-1 Smart Transaction Entry:** Log transactions effortlessly using the **built-in Calculator Keypad**, **Voice-to-Transaction input**, or **Receipt OCR camera scanning**.
- 🧰 **All-in-One Financial Toolkit:** Dedicated built-in utilities for **Currency Conversion** (including `BDT ৳`, `USD $`, and `OMR`), **Net Worth tracking**, **Monthly Recaps**, **Spending Comparisons**, **Income Tracking**, and a **Financial Calendar**.
- 🔄 **Direct GitHub In-App Updates &amp; FCM Alerts:** Receive push notifications on `app_updates` and check for or install the latest APK releases straight from GitHub without leaving the app.

---

## 🚀 Key Features

### 💳 Multi-Wallet &amp; Card Management
- **4 Account Types:** Manage **Debit Cards**, **Credit Cards** (with outstanding balance &amp; billing cycle tracking), **Cash**, and **MFS Wallets** in one unified view.
- **Interactive Virtual Card Previews:** Real-time card styling with custom color themes (*Sapphire Blue*, *Royal Indigo*, midnight slate, emerald, crimson, and more), card network badges (*Visa, Mastercard, American Express, UnionPay*), account subtypes (*Salary, Savings, Current*), and last-4-digit identifiers.
- **Smart Balance Inclusion:** Toggle *"Include in Total Balance"* per wallet to separate savings accounts or credit limits from everyday spending money.

### ⚡ Fast &amp; Frictionless Transaction Logging
- **Expense, Income &amp; Transfers:** Single-page tabs for logging expenses, recording income, and transferring funds between accounts without distorting spending analytics.
- **Built-In Calculator Keypad:** Calculate split bills or multiple items directly inside the amount input (with an optional auto-open keypad toggle and smart back dismissal).
- **Voice &amp; Receipt OCR:** Speak a transaction naturally or snap a photo of a receipt to auto-extract amounts and merchant details.
- **Categories, Subcategories &amp; Nature Tags:** Clean spending/transfer categories, subcategories with strict budget isolation, and spending/transfer nature selection.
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
- **App Lock, Biometrics &amp; Security Questions:** Combine PIN and fingerprint authentication with automatic fingerprint prompting on open, **AES-256 GCM** + **Android Keystore** credential protection, and **Forgot PIN** reset via security questions.
- **Customizable Home, Widgets &amp; Themes:** Reorder or toggle sections on your Home dashboard, use `4×2` and `2×2` dynamic widgets with soft tint strips, liquid-glass styling, and dotted row separators, switch themes (*Sky Cyan*, *Royal Indigo*, light/dark modes), set your preferred start of week, and toggle tactile haptic feedback.

---

## 🎨 Design Language

Hishab Pati is built around a calm, modern **Bento, Liquid Glass &amp; Soft Pastel Gradient** design system:
- **Minimal Bento &amp; Edge Depth:** Clean, uncluttered Bento cards and simplified transaction form surfaces with edge-hugging 3D depth and thin minimal strokes.
- **Floating Frosted Navigation &amp; Soft Tint Widgets:** A translucent pill-shaped bottom navigation bar (*Home, Activity, Plan, Insights*) paired with a floating `+` quick-action button, borderless soft tint strips, and liquid-glass accents.
- **Tactile Micro-Interactions:** Smooth transitions, live interactive card previews, and subtle haptic feedback across interactions.

---

## 📥 Installation

1. Go to the [**Releases**](https://github.com/khanistiak/Hishab-Pati/releases/latest) page.
2. Download the latest **`Hishab.Pati.vX.X.X.apk`** (or `HishabPati-vX.X.X.apk`) file under **Assets**.
3. Open the APK on your Android device (allow *"Install from unknown sources"* if prompted).
4. Start tracking offline immediately—or sign in with Google to enable cloud backup and sync. *(In-app update checks and FCM `app_updates` notifications let you download and install future releases directly inside the app.)*

---

## 🛠️ Tech Stack &amp; Architecture

<details>
  <summary><strong>📐 View Full Architecture &amp; Stack</strong></summary>
  <br />

- **Language:** Kotlin
- **UI Framework:** Jetpack Compose (Material 3 + Custom Bento &amp; Glass components) &amp; Glance Widgets
- **Architecture:** MVVM + Repository Pattern (`StateFlow` &amp; Kotlin Coroutines)
- **Local Persistence:** Room Database, DataStore Preferences &amp; Android Keystore (`AES-256 GCM`)
- **Cloud &amp; Push Messaging:** Firebase Authentication (Google Sign-In), Cloud Firestore &amp; Firebase Cloud Messaging (`app_updates`)
- **Smart Input:** Google ML Kit (Receipt OCR) &amp; Android SpeechRecognizer (Voice Entry)
- **Background Processing:** Android WorkManager (Scheduled Auto-Backups &amp; Reminders)
- **Testing:** JUnit, Robolectric &amp; Firebase Emulator Suite

</details>

---

## 👨‍💻 Developer

Developed with ❤️ in Bangladesh by **Khan Istiak Shahabuddin**

- GitHub: [@khanistiak](https://github.com/khanistiak)
