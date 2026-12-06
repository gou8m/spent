<div align="center">

<img src="docs/icon.png" alt="Spent. app icon" width="112">

# Spent.

**Your money, written down by you. A calm, private, fully manual money tracker for Android.**

[![Download](https://img.shields.io/badge/Download-spent.apk-2654F0?style=for-the-badge&logo=android&logoColor=white)](https://github.com/gou8m/spent/releases/latest/download/spent.apk)
[![Release](https://img.shields.io/github/v/release/gou8m/spent?style=for-the-badge&color=101320)](https://github.com/gou8m/spent/releases/latest)
[![Android 12+](https://img.shields.io/badge/Android-12%2B-101320?style=for-the-badge&logo=android&logoColor=white)](#download)

[**spentonline.in**](https://spentonline.in)

</div>

<p align="center">
  <img src="docs/screenshots/home.png" width="190" alt="Home">
  <img src="docs/screenshots/budgets.png" width="190" alt="Budgets">
  <img src="docs/screenshots/goals.png" width="190" alt="Goals">
  <img src="docs/screenshots/calendar.png" width="190" alt="Calendar">
</p>
<p align="center">
  <img src="docs/screenshots/loans.png" width="190" alt="Loans">
  <img src="docs/screenshots/reports.png" width="190" alt="Reports">
  <img src="docs/screenshots/home-dark.png" width="190" alt="Home, dark">
</p>

## Why Spent.

Nothing to connect and nothing to allow. You write your own entries, and Spent shows where the money goes. It never asks for your bank login, SMS, contacts or location.

## What it does

- **Accounts and transactions** in any currency: bank, cash, cards with credit limits, transfers, and the last four digits to tell similar accounts apart.
- **Smart entry:** the category is picked from the name you type, and you can always change it. A safe-to-spend figure on Home shows what is really free.
- **Budgets and goals** with early warnings, a per-day figure, and money set aside for goals.
- **Bills and recurring items** with reminders, and **loans** in both directions with interest, part payments and repay-by dates.
- **People and groups** for shared expenses, with a running tally and settle-up.
- **Reports, a spending calendar and PDF statements**, plus CSV import.
- **Backup that stays yours:** download a file, pick a folder on the phone, or let Spent copy to a folder in **your own Google Drive** daily, weekly or monthly. Restore from the same place.
- **Private by design:** no ads, no trackers, alerts never show amounts or names, lock with fingerprint or face. Delete your account any time: it is held for 30 days in case you change your mind, or removed at once if you choose.
- Works **offline** and syncs when you are back online. Light and dark.

## Download

**[spent.apk](https://github.com/gou8m/spent/releases/latest/download/spent.apk)** (signed, Android 12 or newer). Open it and allow installs from your browser once when Android asks. The app checks for updates once a day and installs over itself. Google Play is coming.

## How it is built

```text
android-app/   The Android app (Kotlin, Jetpack Compose). Build and release guide: android-app/README.md
src/           The server: Next.js API (/api/v1), sign-in, emails, the legal pages, the pages email links open, and the owner's private dashboard
prisma/        Database schema and migrations (PostgreSQL)
public/        The one-page website (site.html), static files and the app-links file
docs/          Screenshots, the design source scripts, and an archive of finished plans
tests/         Server tests (vitest); the app has its own unit and screenshot tests
```

The app and the server share one database through the token API under `/api/v1`. The website is a single page about the app plus the legal pages; the old web app has been removed. Open work: [TODO.md](TODO.md). History and finished plans: [docs/archive](docs/archive).

## Run the server locally

Node.js 20+ and a PostgreSQL database.

```bash
npm install
cp .env.example .env      # fill in DATABASE_URL, DIRECT_URL, AUTH_SECRET
npx prisma migrate deploy
npm run dev               # http://localhost:3000
npm test                  # server tests
```

## Contributing and security

Bug reports and ideas are welcome: [CONTRIBUTING.md](CONTRIBUTING.md). Please report security issues as described in [SECURITY.md](SECURITY.md).

---

Made by [Goutham Kumar Aare](https://github.com/gou8m) in India. Contact: [help@spentonline.in](mailto:help@spentonline.in)
