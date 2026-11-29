<div align="center">

<img src="docs/icon.png" alt="Spent. app icon" width="96">

# Spent.

**Money, made clear. A calm personal finance app for Android.**

[![Download](https://img.shields.io/badge/Download-spent.apk-1B6B33?style=for-the-badge&logo=android&logoColor=white)](https://github.com/gou8m/spent/releases/latest/download/spent.apk)
[![Release](https://img.shields.io/github/v/release/gou8m/spent?style=for-the-badge&color=0F3D22)](https://github.com/gou8m/spent/releases/latest)

</div>

<p align="center">
  <img src="docs/screenshots/home.png" width="180" alt="Home">
  <img src="docs/screenshots/accounts.png" width="180" alt="Accounts">
  <img src="docs/screenshots/budgets.png" width="180" alt="Budgets">
  <img src="docs/screenshots/reports.png" width="180" alt="Reports">
  <img src="docs/screenshots/loans.png" width="180" alt="Loans">
</p>

## What it does

- **Accounts, transactions and transfers** in any currency, with credit-limit tracking.
- **Budgets and goals** with early warnings, per-day left to spend, and money set aside for goals.
- **Loans** in both directions, with daily interest, part payments and repay-by reminders.
- **Groups** for shared expenses, with a running tally and settle-up.
- **Recurring bills**, reminders, reports, PDF statements, and backup and restore.
- **Private**: no ads, no trackers, no bank linking. Delete your account from Profile.
- Works **offline** and syncs when you are back online.

## Download

**[spent.apk](https://github.com/gou8m/spent/releases/latest/download/spent.apk)** (signed, Android 12 or newer). Open it and allow installs from your browser once when Android asks. The app checks for updates once a day and installs over itself.

## Repository

```text
android-app/   The Android app (Kotlin, Jetpack Compose). Build and release guide: android-app/README.md
src/           The server: Next.js API (/api/v1), sign-in, emails, and the pages the email links open
prisma/        Database schema and migrations (PostgreSQL)
public/        Static files, including .well-known/assetlinks.json for the app's links
docs/          README screenshots
```

The app and the server share one database through the token API under `/api/v1`. Roadmap and history: [TODO.md](TODO.md).

## Run the server locally

Node.js 20+ and a PostgreSQL database.

```bash
npm install
cp .env.example .env      # fill in DATABASE_URL, DIRECT_URL, AUTH_SECRET
npx prisma migrate deploy
npm run dev               # http://localhost:3000
```

## Contributing and security

Bug reports and ideas are welcome: [CONTRIBUTING.md](CONTRIBUTING.md). Please report security issues as described in [SECURITY.md](SECURITY.md).

---

Made by [Goutham Kumar Aare](https://github.com/gou8m) in India. Contact: [help@spentonline.in](mailto:help@spentonline.in)
