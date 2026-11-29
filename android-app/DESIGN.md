# Spent. for Android: design and build brief

Status: draft for approval. Android 12+ only (minSdk 31, target 36). Native Kotlin and Jetpack Compose, no WebView.
The server and database are shared with the website (token API under `/api/v1`); the website will later shrink
to an info page with a download button plus the few pages email links need.

## 0. Decisions so far (2026-11-17)

- Android 12+ only. Play developer account later; first the app is checked as a plain APK on the owner's phone.
- Offline add transaction is wanted: writes are queued on the phone and sent when online (client-made ids so a retry cannot duplicate).
- Several colour themes, chosen in Settings (Mint, Ocean, Sunset, Lavender, Rose, Graphite, AMOLED black, optional Material You).
- Pill-shaped button cards: cards and buttons are fully rounded pills.
- Everything is on hold at this savepoint; the backlog is in TODO.md.

## 1. Principles

1. **Instant.** Every screen opens with saved data (disk cache) and refreshes quietly. Saves appear at once and sync after.
2. **Calm and premium.** Keep the Mint brand (forest green on soft sage; bright mint in dark). Big numbers, generous space, one accent.
3. **Physical.** Springs, not linear tweens. Every tap has a press response and, where it means something, a haptic.
4. **One-handed.** Primary actions in the lower half; sheets instead of full pages for quick tasks.
5. **Edge to edge.** Content draws under the system bars; insets handled everywhere. Predictive back on every screen and sheet.
6. **Honest.** Errors say what happened and how to fix it. Offline shows saved data with a small banner, never a blank screen.

## 2. Reference apps (patterns worth borrowing, nothing copied)

Sources are listicles and open-source Compose apps found by search; screenshots still need a look when we polish.
- **Kibo** (Material You, expressive M3 components, subtle animation), **Minus** (open source, Compose, M3 Expressive alpha), **Cashio** (open source, privacy-first, Compose): study structure and motion.
- **Wallet by BudgetBakers, Spendee, Money Manager, Fold, Jupiter, Monarch, YNAB**: category icons and colours, quick add flows, budget progress, empty states, reports.
- **The X app** (smoothness target): fast scroll, no jank, subtle springs.

## 3. Motion and haptics

- Motion: springs (damping 0.6 to 0.8) for bubbles, sheets and presses; 200 to 300 ms fades for content. No motion longer than 400 ms.
- Sliding bubble: bottom bar and every segmented control or tab row.
- Haptics (`HapticFeedbackType`, honours the system setting, tagged as UI feedback on Android 13+):
  - SegmentTick: tab and segment change, picking a category or account, month picker.
  - Confirm: saving a transaction, settling a loan, goal reached.
  - Reject: failed validation, blocked action.
  - LongPress / ContextClick: long press on a row for quick actions.
  - Sparingly: no haptic on scroll or plain taps.

## 4. Android 12+ features

| Feature | Plan |
|---|---|
| App shortcuts (long-press the icon) | Static: Add expense, Add income. Dynamic: Transfer and the last-used category quick-add. Pinned shortcuts offered from Settings. Launchers show about 4. |
| Widgets (Glance) | Balance + spending, and a quick-add widget; rounded corners, dynamic colour. |
| Quick Settings tile | "Add expense" opens the add sheet. |
| Themed icon | Done (monochrome layer in the adaptive icon). |
| Material You | Optional theme (Settings > Appearance); Mint stays the default. |
| Splash screen API | Done. Icon animates into the first screen. |
| Predictive back | Enabled; sheets and nested screens animate back. |
| Notifications | Channels (bills, budgets, loans, goals, product). Runtime permission asked at a sensible moment, not at launch. |
| Biometric app lock | Optional; blur the app in recents when locked. |
| Per-app language | Declared (English first). |
| Photo picker / share targets | Later. |

Not planned: reading SMS to auto-add transactions (Play restricts the permission).

## 5. Notifications

1. **On the phone (no server, works offline):** bill due, budget at 80% and 100%, loan due or overdue, goal reached. Scheduled with WorkManager from synced data.
2. **Push (needs a Firebase project from the owner):** things the server learns while the app is closed, such as a recurring bill posted. A daily server job sends them through Firebase Cloud Messaging. Tokens are stored per session.

## 6. Screen inventory (build order)

1. Sign in, sign up, forgot password (in-app).
2. **Daily loop:** Home, Transactions (search, filters), Add / edit sheet, details, Accounts and account sheet.
3. Budgets, Goals, Categories (merge, archive, icon picker), Recurring, Loans (interest, history, settle), Reports.
4. Notifications centre, Settings (profile, currency, theme, notification prefs, password, email, app lock), Backup / restore, PDF statements, account deletion.

## 7. Technical approach

- Thin client of the shared API: cached reads, optimistic writes, retry on reconnect. Real offline-first (local database + sync) is a later step if needed.
- Layers: `core` (network, tokens, cache), `data` (models, repository), `ui` (theme, components, screens).
- Performance budget: cold start under 1 s on a mid-range phone, no dropped frames in lists, baseline profile shipped, R8 on.
- Security: refresh token encrypted with a Keystore key; no secrets in the app.

## 8. Play Store

- Signed Android App Bundle, target API 36, 64-bit.
- Privacy policy URL, Data safety form (account email, financial info the user enters, nothing sold), content rating, in-app account deletion plus a web deletion URL.
- Personal developer accounts created after Nov 13, 2023 must run a closed test with at least 12 testers opted in for 14 days before production access (about 2 weeks plus review).

## 9. Website retirement (last)

1. App reaches parity and is live on Play.
2. Website freezes (no new features), becomes: what the app is, download button, privacy, terms, and the verify-email / reset-password / delete-account pages.
3. Server and database stay; they are the app's backend.
