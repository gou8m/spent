# Next work (decided 2026-12-06): backup to Google Drive, 30-day account deletion, and every email

Status: **built in the working tree on 2026-12-06, not deployed, migration not applied.** This is the very next thing to do. Order: (1) screens for the owner to confirm, (2) database and server, (3) app, (4) emails, (5) legal text and Play forms, (6) test end to end. Nothing is deployed or made live without the owner's word.

## 1. Backup to Google Drive: daily, weekly, monthly

The person's own Google Drive holds the copies, in a folder Spent creates. Spent sees only the files it made (`drive.file` access). Details of setup and cases: `DRIVE_BACKUP_PLAN.md`.

| Kind | Closes at | Name | Kept |
|---|---|---|---|
| **Daily** | 23:59 of that day | `spent-daily-2026-12-06.json` | last 7 |
| **Weekly** | Sunday 23:59 | `spent-weekly-2026-W49.json` | last 8 |
| **Monthly** | last day of the month, 23:59 | `spent-monthly-2026-12.json` | last 12 |

- "Daily" means the records up to 23:59 of that day. The phone cannot run at an exact minute, so the job runs in the small hours after the day closes and the file holds everything dated up to 23:59 of the day it is named for (by each record's own time stamp).
- Each kind has its own switch. Weekly is on by default; daily and monthly are offered on the same screen.
- Backup now (manual) and Restore (choose from the list, grouped by kind) are on the same screen.

**The gap, and how we hold it for them.** A Drive file cannot contain what was entered after it closed. If someone loses their phone at 22:00, their last daily backup stops at 23:59 of the day before, so about 22 hours would be missing from Drive. Nothing is lost, because the live copy on our server is always current; it is what a new phone loads after signing in. We keep it for them, in two ways:
1. **While the account is active:** the server copy is the master. Drive is the person's second copy for the case where they lose their account.
2. **After a deletion request:** 30 days hold (below), so a mistake can be undone.
Entries saved offline and not yet sent exist only on the phone and cannot be recovered after a loss. The screen says so plainly.
*Owner to confirm: is this the meaning of "we hold that for them", or should the server also keep its own dated snapshots (extra storage and cost)?*

**Screens to design (images first, light and dark):** Backup and restore home with the three kinds; connect to Drive (explains the access); a kind's schedule and last result; Backup now progress; Restore list grouped by kind with dates and sizes; confirm restore; states for disconnected, Drive full, access removed, offline, never backed up; the "held for you" explanation.

## 2. Account deletion with a 30-day hold

Today deleting an account removes everything at once (`actions/account-deletion.ts`). New behaviour:

1. **Request:** the person types their email. The account is marked for deletion with a date 30 days ahead. Sign-ins end, push tokens are removed, reminders and birthday emails stop, the data is hidden from the app but kept.
2. **During the 30 days:** signing in shows "Your account will be deleted on <date>" with **Restore my account** and **Delete now**. Registering again with the same email is refused with a pointer to restore. Backups and statements the person downloaded, and their Drive copies, stay theirs.
3. **Day 30:** a daily job deletes everything, using the existing deletion routine, after sending the final email.
4. **Database (additive):** `User.deletionRequestedAt` and `User.deletionDueAt`. Everything that lists or reads users (cron jobs, push, emails, sign-in, API sessions) skips accounts that are pending.
5. **Cron limit:** Vercel Hobby allows only a couple of scheduled jobs. Birthdays, push and the purge/reminders may need to share one daily route.
6. **Legal and forms:** terms, privacy, contact, the in-app copies and the Play data safety and account deletion answers must say "deleted after 30 days, or at once if you choose Delete now".

## 3. Email, end to end

Today (`lib/email.ts`, sent with Resend, shared layout in `lib/email-layout.ts`): verify email, password reset, email-change confirmation, birthday.

| # | Email | Goes to | When | Essential? |
|---|---|---|---|---|
| 1 | Verify your email | new person | sign-up (exists) | yes |
| 2 | **Welcome** | new person | after verifying: first steps, app download link | no |
| 3 | Reset your password | the person | request (exists) | yes |
| 4 | **Password changed** | the person | after a change or reset | yes |
| 5 | Confirm new email | new address | change request (exists) | yes |
| 6 | **Email was changed** | old address | after the change | yes |
| 7 | **New sign-in** | the person | first sign-in on a new phone | optional |
| 8 | **Deletion requested** | the person | at request: date, what is kept, Restore link | yes |
| 9 | **Deletion in 7 days** | the person | day 23 | yes |
| 10 | **Account restored** | the person | on restore | yes |
| 11 | **Account deleted** | the person | day 30, sent just before the data goes | yes |
| 12 | **Backup to Drive is failing** | the person | after 7 days of failures (also in the app) | optional |
| 13 | **Drive access removed** | the person | when Google reports it | optional |
| 14 | **Data restored from a backup** | the person | after a restore (it replaces everything) | yes |
| 15 | **All data cleared** | the person | after Clear all data | yes |
| 16 | Happy birthday | the person | birthday (exists) | no, add an opt-out |

Rules: no amounts or account details in any email (as with push). Optional ones can be switched off in Preferences; essential ones cannot. Plain-text version of each. Same look as the app (blue, Inter or a system font; the current emails load a Google font, which is better dropped).

Infrastructure: sender addresses and reply-to; SPF, DKIM and DMARC checked for the domain; a log table (type, person, time, result) so nothing is sent twice and failures retry; Resend webhooks for bounces and complaints (stop mailing an address that bounces); a preview page for the owner; every email tested in a mail client light and dark.

## 4. Decisions

Decided: **1.** the server copy is the data we hold; no extra dated snapshots (2026-12-06). **5.** The owner does the Google Cloud setup, guided step by step (project number 418380397761, package `in.spentonline.app`, release key SHA-1 `E4:5D:98:B3:B9:D6:41:50:EE:A4:4A:25:0C:77:95:ED:2B:10:9C:0F`; these are public identifiers, not secrets).

**2.** Keep 7 daily, 8 weekly and 12 monthly backups; all three are on by default once Drive is connected (the owner left it to us, 2026-12-06).
**3.** Yes: **Delete now** sits next to the 30-day deletion.
**4.** No optional emails. Dropped from the plan: welcome (2), new sign-in (7), backup failing (12), Drive access removed (13). Only the essential emails are sent, plus the birthday email that already exists, left as it is. The email list is therefore: verify, reset, password changed, confirm new email, email changed, deletion requested, deletion in 7 days, account restored, account deleted, data restored, data cleared, birthday.
**5.** Google Cloud setup done by the owner (2026-12-06).

Nothing is open except the screens themselves, which are drawn first and confirmed by the owner before any code.

### Original questions

1. "We hold that for them": app and server copy only (suggested), or extra server snapshots?
2. Daily, weekly and monthly: are the keep counts (7, 8, 12) right? Which are on by default?
3. Deletion: offer **Delete now** next to the 30 days (suggested, some people will want it)?
4. Email: which of the optional emails do you want at all (7, 12, 13)? Drop the welcome email?
5. Google Cloud setup for Drive (about 10 minutes, done by the owner), see `DRIVE_BACKUP_PLAN.md`.

## 5. Screens drawn (2026-12-06), waiting for the owner to confirm

`docs/design/porcelain/images/next/`: 191 and 192 backup and restore with Drive (connect, daily/weekly/monthly, restore list, confirm, Drive full, access removed); 193 and 194 deleting an account (30 days or now, signing in while waiting, same email again, restored); 195 and 196 emails (password changed, email changed, data restored, data cleared, deletion requested, 7 days left, restored, deleted). Script: `docs/design/porcelain/screens-backup-delete-mail.js`. No code until these are confirmed.

## 6. Built (2026-12-06), what is left before it can go live

- **Simplified UI:** Drive backup is one choice, WhatsApp style: Daily (default) / Weekly / Monthly / Never, plus Back up now and Restore. Inside, Daily also writes the weekly (Sunday) and monthly (month end) copies, Weekly writes weekly and monthly, Monthly only monthly; keep 7 / 8 / 12. Code: `platform/DriveNames.kt`, `DriveBackup.kt`, `ui/screens/DriveSection.kt`, test `DriveNamesTest`.
- **Deletion:** `src/lib/account-deletion.ts`, `actions/account-deletion.ts` (`now` flag), login and Google routes answer `deletion-pending` with a 15-minute pass, `/auth/register` op `deletion` (restore / now), pending accounts are refused in `authedRoute`, web sign-in and register. The daily birthdays cron also sends the 7-day reminder and removes accounts when due (Hobby cron limit).
- **Emails:** new look (blue, system fonts) and 8 new ones in `lib/email.ts`: password changed, email changed (to the old address), deletion requested, 7 days left, restored, deleted, data restored, data cleared.
- **App:** sign-in sheet for an account in its hold (Restore my account / Delete now), delete sheet with In 30 days / Delete now.
- **Not done:** email log table and Resend bounce webhook; applying migration `20261206150000_account_deletion_hold` (additive); deploy; Play data safety / account deletion forms; testing Drive against a real phone and Google account.
