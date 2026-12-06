# Porcelain redesign and native Android release: agenda

Branch: `design/porcelain` (from `main`). Status: **approved to start (images first, current navigation, light and dark, new features one by one). Phase 1 approved. Phase 2 (sections B and C) approved. Phase 3 (section D) approved. Phase 4 (sections E to I) approved. Phase 5 (sections J to L) approved. Phase 6 (sections A, M, N) approved. Phase 7 (sections O and P) done.** Nothing in the app has changed.

A tick in the inventory means the screen is drawn in both themes, not built. Phase 2 files: `sample-data.js`, `lib.js`, `screens-main.js`, `images/main/`. Phase 3: `screens-money.js`, `images/money/`. Phase 4: `screens-plan.js`, `images/plan/`. Phase 5: `screens-people.js`, `images/people/`.

Phase 1 files: `tokens.json` (colours, type, spacing, corners), `build-foundations.js` (readability check and drawing), `images/`.

The inventory below was taken from the Android app's code (`android-app/app/src/main/java/app/spent`).

## The website (owner, 2026-12-04)

- The website stays and the backend works as it does today.
- It will **show** one page about the app with a download button, plus pages such as terms, privacy, acceptable use and contact. The web app (sign in, Home, transactions and the rest) is no longer offered.
- Download button: the APK now, a Google Play link later.
- iPhone and computer users losing access is accepted.
- Tags and undo after delete are added to the app first.
- **Order:** finish and test the app, release it, then change the website. Nothing is deployed without the owner's say.
- Kept working: the API, email verification and password reset links, privacy and account deletion addresses, background jobs.
- Fix with that change: the live privacy page names Seoul; the database is in Mumbai.

## Server changes held for the app release

Deploy these together with the app release, not before (owner, 2026-12-04):

- Porcelain statement PDF for the app (`lib/pdf/statement-pdf.ts`, `api/v1/statement`, `next.config.ts`, Inter fonts in `src/app/_font`). The website's PDF is unchanged.

## Improvements approved on 2026-12-06 (screen by screen)

The owner confirms each screen before the next. No APK until asked.

| # | Item | State |
|---|---|---|
| 1 | Calendar: card, pill legend, full-width filters, fewer dots | built, waiting for confirmation |
| - | Spoken labels on icon-only buttons | done (no visual change) |
| A | Swiping between bottom-bar pages follows the finger | built, waiting |
| B | New entry: tags removed, note required | built, waiting |
| C | Menu is a side drawer (design 163 C) | built, waiting |
| D | Calendar card is the spend bar (design 172, 1) | built, waiting |
| E | Category spending in the menu; editing under Edit and in Settings | built, waiting |
| F | More icons library in category, goal and account forms | built, waiting |
| G | Loan payment from one of your accounts | built, waiting |
| H | CSV import (Backup and restore, then Import) | built in the app; needs the server deploy of two actions, held with the release |
| I | Back from People or Groups returns to Timeline | built, waiting |
| J | Categories icons in menu and Settings | built, waiting |
| K | App icon: Midnight (option 2) | built into the icon files, waiting |
| L | Android 12 notification bug and import crash on Android 12 (lint) | fixed |
| M | Startup profile and fewer repeated reloads after saving | built |
| N | Safe to spend card on Home | built |
| O | Recent merchants as chips on a new entry | built |
| P | Get started is three slides | built |
| Q | Report a problem (opens an email, nothing sent by itself) | built |
| R | Add account: no UPI, Type is a dropdown, optional last 4 digits for banks and cards | built; the last 4 digits need the server change below |
| S | Terms, privacy and the other legal pages updated; database in Mumbai | edited in the app and in the website files; website not deployed |
| T | Single web page for spentonline.in (premium, light only) | designed, not built |
| - | Not done: weekly Google Drive backup (needs your Google Cloud setup), Loans/People/Groups as one area (needs design), holiday alerts off by default (database default) | open |

## Server changes waiting for the owner's OK to deploy together

- Account last 4 digits: new column `Account.last4` (migration `20261206120000_account_last4`, additive).
- CSV import: the two import actions added to the app's API.
- Porcelain statement PDF for the app.
- Legal pages (terms, privacy, acceptable use, contact): wording and Mumbai.

Until they are deployed the app still works: import shows a polite message, last 4 digits are not saved, and the PDF is the old green one.
| 2 | Safe to spend on Home | next |
| 3 | Recent merchants as chips when adding | |
| 4 | Get started: 3 slides instead of 7 | |
| 5 | Loans, People and Groups as one area | needs designs first |
| 6 | CSV import | needs the two import actions added to the API (server deploy) |
| 7 | Weekly automatic backup | see docs/DRIVE_BACKUP_PLAN.md |
| 8 | Send a crash report | |
| 9 | Reload only what changed after saving | no visual change |
| 10 | Holiday alerts off by default | needs a database default change and deploy |
| - | Offline edit and delete | already existed |

## Release scope (owner, 2026-12-04)

Future releases are the **Android app**: a signed APK and a signed AAB. The website changes once, as described above.

- Until that step, this branch has no website changes: `src/` matches `main`.
- The existing server stays as it is, because the app reads and writes through it. Anything that needs a server change is asked about first.
- Version code goes up with every build handed over. Version name is shown in the app.
- APK: for installing directly on a phone. AAB: for Google Play.
- Google Play also needs web addresses for the privacy policy and account deletion. The live pages serve that today; if an app feature changes what data is handled (push notifications would), that text has to be updated before release, which needs your say.

**Each release:** raise the version, run the tests, build APK and AAB, check both signatures, install over the previous version on a real phone, write the release notes.

## Standing rules

- **Ask before building any new feature or option.** Redesigning something that exists needs no extra approval; adding something that does not exist does.
- Owner, 2026-12-03: where a suggestion concerns the app's correctness as a money app, go ahead and do it. New features (section Q) are still asked about.
- The app is a genuine, independent native Android app (requirements in section R). The redesign and those requirements are delivered together.
- The live website and its API keep working throughout; this work does not change them.
- No push, deploy or release without the owner's say. Signing keys and passwords are never committed.

## Layout rules asked for by the owner

- **Popups fit their content.** No fixed heights and no empty band above the button. A popup grows up to about 92% of the screen, then its middle scrolls and the button stays pinned. This changes the app's add and edit transaction popup (fixed at 92% today), the category list (fixed at 80%), category details (fixed at 90%) and the split popup (fixed height). It should resize smoothly when the content changes.

## Where things stand

Phases 1 to 7 are drawn and approved or accepted. Next: phase 8 (coverage check), then the build phases.

**Layout rule from phase 7:** very large totals shrink to fit instead of being cut off.

**Fixed in the app on this branch (not released; nothing pushed or deployed):**
- Load failures were never shown, and some screens claimed there was nothing (Budgets, Notifications, Suggested categories, activity and contribution lists). Covered by `LoadFailureTest`.
- Privacy policy named Seoul; the database is in Mumbai (app only; the live website still says Seoul).
- The restore warning left out groups (app only).
- "1 days left", "Show 1 results", the "recurring items" count and the US bank hint.
- Changes reach users only with a new APK or AAB.

## Behaviour changes approved for the build

- ~~Show refunds in green.~~ Not needed: the app already does. The mockup had drawn it wrong.

## Before any push

- Decide whether the design images stay in git (57 MB so far). The scripts can redraw them; removing them also means rewriting the earlier commits on this branch.

## Sign-in and brand changes asked for by the owner

- The logo is blue: the "Spent." wordmark and the app icon. In the build this covers the launcher icon, themed icon, splash, widget and notification icon. The website, emails and Play listing are not covered unless asked.
- **App icon position (asked for by the owner):** in today's launcher art the dot sits about 41px (of 432) below the S, so the icon looks off-centre. Fixed artwork: `icon/res/`, made by `icon/make-icon.py`, preview `icon/icon-before-after.png`. It covers the launcher and themed icons. In the build, the animated splash (`SplashScreen.kt`, which places its dot by number) needs the same baseline position, and the widget and notification icon need checking. It reaches phones only with a new APK.
- Sign in: remove "See how Spent works". First-time users still see Get started, and Settings keeps How to use.
- Create account: currency is a drop-down, and the screen is kept minimal (no subtitle, one screen). The password rule, age rule and currency limit sit behind (i) buttons.

## Wording fixes approved for the build

- Account name hint: "e.g. Chase Checking" becomes "e.g. HDFC Savings".
- Filter button: "Show 1 results" becomes "Show 1 result".
- Budgets: "1 days left" becomes "1 day left".
- Recurring: "4 recurring items" under "Committed each month" becomes "4 bills".

## Decisions needed before work starts

| # | Question | Suggested answer |
|---|---|---|
| 1 | The app will be built (section R). Approve all screen images first? | Yes. Build only after the screens are approved. |
| 2 | Keep today's navigation (Home, Transactions, Accounts, Settings, with a floating add button)? | Yes. The redesign changes the look, not where things are. |
| 3 | Light and dark? | Both. The app already has System, Light and Dark. |
| 4 | Missing features (section Q): design them too? | Decide one by one. They need new code, not only new looks. |

## Corrections to the 20 mockups already made

These were wrong against the app and get redrawn:

- Bottom bar showed Home, Budgets, Reports, Settings. The app has **Home, Transactions, Accounts, Settings**. The add button floats bottom right, on Home and Transactions only.
- Budgets, Calendar, Categories, Goals, Recurring and Reports open from the **Menu** sheet.
- Loans showed Loans / People / Groups tabs. The app has **Timeline / People / Groups** inside Transactions. Loans opens from Accounts.
- Home was missing the app's order: header, birthday banner, Get started list, balance, cash flow, recent, quick goals, upcoming, budgets.
- Settings, App lock and Notifications showed rows, text and alert types that do not match the app.

## Phases

| Phase | Work | Ends with |
|---|---|---|
| 0 | This agenda | Your approval |
| 1 | Foundations: colours (light and dark), type, spacing, icons, buttons, fields, chips, cards, sheets, dialogs, toasts, charts, nav | One style sheet image for approval |
| 2 | Main tabs: sections B and C | Review |
| 3 | Money entry: section D | Review |
| 4 | Money tools: sections E to I | Review |
| 5 | People: sections J to L | Review |
| 6 | Settings and account: sections A, M, N | Review |
| 7 | States and phone surfaces: sections O and P | Review |
| 8 | Coverage check against the code, dark mode pass, small-phone and large-text pass | Final set |
| 9 | Close the architecture gaps in section R, with no change in behaviour | Tests pass |
| 10 | Build the approved screens, one section at a time, tests after each | Test APK |
| 11 | Release work: signed APK and AAB, listing assets, security review, release notes | Release files |
| 12 | Install and upgrade check on physical phones (needs the owner's devices) | Sign-off |

## Full inventory

### A. First run and sign-in
- [x] Splash
- [x] Get started (7 slides, Skip, Next)
- [x] Sign in (email, password, Google)
- [x] Create account (name, email, password with its rule shown, date of birth, phone, currency)
- [x] Check your email, resend verification
- [x] Forgot password
- [x] Reset password from email link: form, expired, unusable, done
- [x] Verify email and confirm new email: checking, success, failed
- [x] Session ended
- [x] App lock screen

### B. Home
- [x] Header with notification count and Menu
- [x] Birthday banner
- [x] Get started checklist
- [x] Balance card, cash flow chart
- [x] Recent transactions, quick goals, upcoming bills, budgets
- [x] Menu sheet (6 tiles)
- [x] Notifications screen

### C. Transactions and accounts
- [x] Transactions timeline with search and running list
- [x] Upcoming section (collapsed and open)
- [x] Filters sheet (date, account, category, tag, amount)
- [x] Waiting to send / failed to send banner
- [x] Accounts: net worth, groups, other-currency note, Loans card
- [x] Reorder accounts mode
- [x] Add and edit account (8 types, bank kind, credit limit, icon, emergency fund)
- [x] Account details: balance chart, credit limit, activity, archive, delete

### D. Add and edit a transaction
- [x] Expense, income, transfer
- [x] Transfer in another currency (exchange rate, recipient gets)
- [x] Transfer to others (gift, payment or loan)
- [x] Category sheet with search and most used
- [x] Merchant or source, note, date, more details
- [x] Lending and borrowing questions, interest, repay-by date
- [x] Loan repayment: pick loans, part payment choices
- [x] Goal contribution
- [x] Repeat and schedule questions (day rule, salary, bonus)
- [x] "Use this account?" and "use your last one?" prompts
- [x] Details, delete confirm, duplicate, edit, split with a group
- [x] Field errors and save errors

### E. Budgets
- [x] List with month picker, hero, archived and restore
- [x] Details: daily average, per day left, spending by week, transactions
- [x] Add and edit (period, custom dates, categories, icon)
- [x] Archive and delete confirms, over-budget state

### F. Goals
- [x] List with summary, archived
- [x] Details with contributions
- [x] Add money
- [x] Add and edit (icon, colour, target date, saving account, monthly amount)
- [x] Delete confirm, reached state

### G. Recurring
- [x] List with filters and committed each month
- [x] Details: pause, resume, delete
- [x] Add and edit, with the schedule questions
- [x] Needs your amount
- [x] "Confirm this amount" sheet for bills that vary (opens from Recurring)

### H. Calendar and reports
- [x] Month grid, account and type filters, month summary
- [x] Day sheet, add on this day
- [x] Coming up, holidays, legend
- [x] Reports: week, month, year, custom range
- [x] Story card, insight, top categories, where it went, monthly spending

### I. Categories
- [x] Expense and income lists, subcategories
- [x] Row menu (move up, move down, edit, merge, archive, delete)
- [x] Add and edit (icon, colour, parent)
- [x] Details with this month, last month, budgets covering it
- [x] Merge sheet, suggested categories sheet

### J. Loans
- [x] Open and closed lists, owed and owing totals
- [x] Loan overview with history
- [x] Record payment (keep open, stop interest, waive, move to new loan)
- [x] Edit terms
- [x] Add an existing loan (outside Spent)
- [x] Reopen, remove payment, delete confirms

### K. People
- [x] People list with search, pinned, filters
- [x] Chat for a person, a shop or a bank
- [x] Chat options: pin, mute reminders, merge, mark all square
- [x] Same person? sheet
- [x] Share a summary, send a reminder (menu items drawn; both open Android's own share sheet)

### L. Groups
- [x] Group list, new group
- [x] Group details with balances and expenses
- [x] Add and edit expense (equal, exact, percent, shares)
- [x] Settle up, payment history
- [x] Manage: rename, add person, archive, restore, delete
- [x] Split from an existing transaction

### M. Settings and profile
- [x] Settings: profile card, Account, Data, Help and support, Sign out, version
- [x] Profile: avatar picker, name, email, phone, birthday
- [x] Delete account
- [x] Change password
- [x] Preferences: currency (3 changes), theme, five alerts
- [x] On this phone: app lock, phone alerts
- [x] Phone alert permission prompt

### N. Data and about
- [x] Backup and restore: download, restore, replace confirm, clear all data
- [x] Download statement (PDF)
- [x] Share app (menu row drawn; opens Android's own share sheet)
- [x] About
- [x] Terms, privacy, acceptable use, contact (legal pages drawn for their first screen; the rest is the same text style)

### O. States (for every screen that has them)
- [x] Loading skeletons
- [x] Empty: transactions, no search match, accounts, budgets, goals, recurring, categories, loans, people, groups, reports
- [x] Could not load, not found
- [x] Offline and saved-data states (what exists: queued entries banner and messages; the rest is proposed in section Q)
- [x] Short messages (Android toasts)
- [x] Very long names and very large amounts
- [x] Multiple currencies

### P. Outside the app
- [x] App icon and themed icon
- [x] Quick-add widget
- [x] Quick Settings tile
- [x] App shortcuts (add expense, add income, transactions)
- [x] Phone notifications, single and summary
- [ ] Emails and email-link web pages (only if you want the website matched)

### Q. Missing today (suggestions, not yet approved)
- [ ] In-app update prompt. `android-app/README.md` says the app checks once a day, but I found no such code. **Check this first**, whatever happens with the redesign.
- [ ] Balance and spending widget (planned in `android-app/DESIGN.md`)
- [ ] Offline edit and delete (`TODO.md` lists only offline add; confirm in code)
- [ ] Automatic Google Drive backup (planned in `TODO.md`)
- [x] **Built (4.0.4):** Undo after delete, for entries with no loan or goal money (the website's rule)
- [x] **Built (4.0.4):** adding tags to a transaction
- [ ] CSV import of a bank statement: **only the website has it.** Decide before the website changes.
- [ ] Undo right after saving (website only)
- [x] **Built (commit 8d5a2eb):** load failures with Try again, a warning on figures that may be old, and a reload on return to the app
- [ ] Balance forecast
- [ ] Group members with invites, and UPI settle-up links

### R. Native app requirements (owner's brief)

Checked against `android-app/` on `design/porcelain`. "Present" means found in the code or build setup, not tested on a phone.

**No wrapper of any kind** (no TWA, Bubblewrap, WebView, PWA package or website screens inside the app)
- [x] No WebView or Custom Tabs found in the app source
- [ ] Final check on the release build: every screen works without loading the website

**Technology**
- [x] Kotlin, Jetpack Compose, Navigation Compose, coroutines and Flow
- [x] HTTP client (OkHttp; Retrofit is optional under the brief)
- [x] WorkManager (used for phone alerts)
- [x] Android Keystore (sign-in token) and BiometricPrompt (app lock)
- [ ] Material 3 Expressive. The app uses standard Material 3. Check which Expressive parts are in a stable release before adopting them, since the brief also requires stable dependencies
- [ ] Room for local data. Today: files on disk
- [ ] DataStore for preferences. The library is declared, but preferences use SharedPreferences. Moving must keep existing users signed in with their settings
- [ ] WorkManager for background sync. Today the offline queue is sent when the connection returns while the app is running

**Architecture**
- [ ] Split the single `app` module into core (designsystem, network, database, datastore, common), data, domain and one module per feature (dashboard, transactions, accounts, budgets, goals, categories, loans, groups, calendar, reports, notifications, settings)

**Backend**
- [x] Authenticated, versioned API (`/api/v1`) shared with the website
- [ ] Audit: every feature has an endpoint; add missing ones without breaking the website
- [ ] Audit: no money calculation is duplicated in the app without need
- [ ] Reliable sync, and offline behaviour stated clearly for each action

**Release deliverables**
- [ ] Production-ready signed APK
- [ ] Signed Android App Bundle (.aab) for Google Play
- [x] Release configuration with shrinking and signing read from a file that is not committed
- [x] Version name 4.0.0, version code 100 (raise for each release)
- [x] App id `in.spentonline.app`, app name, adaptive icon, splash screen
- [ ] Permissions review (today: internet, network state, notifications, biometric)
- [ ] Play App Signing set up to match Google's requirements, keeping updates working for phones that already have the app
- [ ] Privacy and security review
- [ ] Play Store screenshots, listing text and graphics
- [ ] Release notes
- [ ] Installation and upgrade check

**Acceptance: the app is complete only when all of these are true**
- [ ] Opens straight into the native app
- [ ] Provides all supported Spent functionality and signs in against the existing backend
- [ ] No placeholder screens and no buttons that do nothing
- [ ] Release build checks pass
- [ ] Financial correctness tests pass
- [ ] Signed release APK and AAB generated and verified (a debug build does not count)
- [ ] Installed and tested on physical Android devices

## How mistakes are prevented

1. Each screen is drawn from its source file, using the app's own labels and fields.
2. Sample numbers come from one shared set, with totals checked by script.
3. Every image is opened and looked at before it is handed over.
4. Phase 8 ticks this list against the code.
5. In phases 9 and 10, tests run after each section and nothing is pushed or released without your say.

These steps reduce mistakes but cannot rule them out, so each phase ends with your review. Screens drawn as pictures are not tested on a phone until phase 10.
