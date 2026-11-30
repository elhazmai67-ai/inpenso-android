# Inpenso for Android

Android (Kotlin + Jetpack Compose) port of the iOS app **Inpenso / iExpense**
(original: https://github.com/VintusS/Inpenso, MIT License, © Dragomir Mindrescu).

Same features, same screens:

- **Home** – monthly cashflow, income / spent / net, budget progress, last-7-days chart, top categories, recent transactions
- **Analytics** – Overview, Trends, Insights, Budget tabs (charts, smart insights, spending patterns, budget history & suggestions)
- **Transactions** – month picker, search, sort, type filter, category filter, swipe to delete/edit, undo, long-press menu
- **Add / Edit transaction** – expense or income, category grid, date picker, notes
- **Settings** – theme (Light/Dark/System), 11 currencies, default category, category management (add / edit / hide / restore / reset / drag to reorder), export / import JSON, reset data
- **Cards** – store bank cards (HDFC, SBI, Union Bank, ICICI, Axis, Other) with bank-styled card faces; details are encrypted (Android Keystore AES-256) and hidden until you unlock with fingerprint / face / PIN; auto-locks after 60 s and when you leave the app; screenshots blocked while cards are visible; CVV & PIN are never stored
- **New UI** – greeting + stacked cards, quick actions, Manage Expenses list, floating pill navigation, light & dark theme, smooth animations
- **Widget** – monthly spend + budget progress (add it from your home screen widgets)
- **App shortcut** – long-press the app icon → "Add expense"

All data stays on the phone. Export files use the same JSON layout as the iOS app.

## APK banane ke 2 tareeke

### 1. GitHub se (phone se bhi ho jata hai, Android Studio nahi chahiye)
1. Is poore folder ko ek naye GitHub repo me upload karo (`.github` folder samet).
2. Repo → **Actions** tab → "Build Android APK" workflow chalega (ya **Run workflow** dabao).
3. Build khatam hone par repo ke **Releases** (right side) me `app-debug.apk` milegi. Download karke install karo
   (Settings me "Install unknown apps" allow karna padega).
   Ya Actions run ke andar **Artifacts → Inpenso-debug-apk** se bhi mil jati hai.

### 2. Android Studio se
1. Android Studio (Koala ya naya) me **Open** → is folder ko chuno.
2. Gradle sync hone do, phir **Run ▶** ya **Build → Build APK(s)**.

## Tech
Kotlin 1.9.24, Jetpack Compose (BOM 2024.06), Material 3, minSdk 26, targetSdk 34.
No third-party libraries; charts are drawn with Compose Canvas.
