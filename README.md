# 📱 MoneyNootam - Smart Personal Finance & Wealth Tracker

![Android](https://img.shields.io/badge/Platform-Android-green.svg)
![Language](https://img.shields.io/badge/Language-Java-orange.svg)
![Architecture](https://img.shields.io/badge/Architecture-MVVM-blue.svg)
![Database](https://img.shields.io/badge/Database-Room%20SQLite-red.svg)
![UI](https://img.shields.io/badge/Design-Material%203-purple.svg)

**MoneyNootam** is a modern, privacy-first personal finance and wealth management Android application designed to simplify daily budgeting, automate micro-investments, track peer-to-peer loans, and provide AI-driven financial insights with a bilingual (Tanglish & English) conversational AI assistant.

---

## 🌟 Key Features

### 1. ⚡ Daily AutoPay & Wealth Creation
- **Micro-Investment Automation**: Automate daily contributions into Digital Gold, Silver, and Mutual Fund SIPs.
- **Smart Rebalancing**: Deducts investments from your daily available balance and credits them directly into your accumulated **Wealth & Saved Assets** bucket.
- **Catch-up Engine**: Automatically reconciles missed days when the app is launched.

### 2. 🤝 Peer-to-Peer Lent & Loan Tracker ("Kadan Tracker")
- **Friend Loans Tracking**: Record money lent to friends or family with dynamic pending loan status.
- **One-Tap Rebalance**: When a loan is marked as returned (`Mark Returned ✓`), the amount automatically restores back into your Available Balance without manual duplicate accounting.

### 3. 🤖 Nootam AI - Bilingual Financial Assistant
- **Bilingual NLP Engine**: Understands and speaks both conversational **Tanglish (Tamil-English)** and **English**.
- **Context-Aware Insights**: Answers live questions about your net available balance, pending loans, and active AutoPay rules.
- **Financial Coaching**: Guidance on the 50/30/20 budgeting rule, emergency funds, debt payoff (Avalanche vs. Snowball), and smart savings hacks.
- **100% Offline & Private**: Zero external API calls; your private financial data never leaves your device.

### 4. 📊 Visual Analytics & Historical Navigator
- **Interactive Visualizations**: Powered by **MPAndroidChart** featuring Donut/Pie charts for category breakdowns and 3-pillar cashflow bar graphs.
- **24-Month History Navigator**: Browse, analyze, and compare financial statements across past months.
- **Monthly Journal & Notes**: Save personal financial goals, learnings, and budget notes for every month.

### 5. 🛡️ Resilient Data Architecture & Backup
- **Room SQLite**: Robust schema versioning with explicit migrations (`MIGRATION_1_2`, `MIGRATION_2_3`).
- **Android Cloud Backup**: Google Drive auto-backup integration ensuring data persistence across reinstalls.
- **One-Tap JSON Backup & Restore**: Export local encrypted/formatted backups to share or restore instantly.

---

## 🛠️ Tech Stack & Architecture

- **Language**: Java
- **Architecture**: MVVM (Model-View-ViewModel) + Repository Pattern
- **Local Storage**: Room Persistence Library (SQLite), SharedPreferences
- **Data Visualization**: MPAndroidChart
- **UI Components**: Material Design 3 (Material3), ViewBinding, Custom BottomSheets
- **Authentication**: Native Android AccountManager & Google Play Services Auth
- **Build System**: Gradle Kotlin DSL (`build.gradle.kts`)

---

## 🚀 Getting Started & Build

### Prerequisites
- Android Studio Ladybug / Meerkat or newer
- JDK 17 or higher
- Android SDK API 24 (Android 7.0) minimum, targeting API 35 (Android 15)

### Clone & Build
```bash
# Clone the repository
git clone https://github.com/YOUR_USERNAME/moneynootam.git
cd moneynootam

# Build Debug APK
./gradlew assembleDebug

# Build Release APK
./gradlew assembleRelease
```

---

## 📄 License
This project is open-source under the [MIT License](LICENSE).
