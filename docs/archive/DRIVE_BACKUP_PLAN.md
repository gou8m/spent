# Automatic Google Drive backup: plan (not built)

> **Update 2026-12-06:** this is the next work, and it now covers daily, weekly and monthly backups, a 30-day hold on deleted accounts, and every email. The full plan is in `NEXT_WORK.md`; this file keeps the Drive details.

## What the person gets

- In Backup & restore: **Back up to Google Drive** (off until turned on).
- Turning it on opens Google's own consent screen once. Spent then creates a folder named **Spent** in My Drive.
- A backup runs by itself (daily, weekly or monthly; weekly by default), on any network or Wi-Fi only.
- The screen shows the last backup time, **Back up now**, **Restore from Drive** and **Turn off**.

## Access asked for

Only `https://www.googleapis.com/auth/drive.file`: Spent can see and change **files it created itself**, nothing else in Drive. Google classes this scope as non-sensitive. It is not a manifest permission and is independent of how the person signs in to Spent.

## Files

| Item | Choice |
|---|---|
| Folder | `Spent` in My Drive, visible to the person |
| Latest copy | `spent-backup-latest.json`, updated in place |
| History | one dated file per run, newest 8 kept, older ones removed |
| Format | the same JSON the app downloads today |

If the person deletes or renames the folder, the next run finds it by its stored ID or creates a new one. Only files Spent made are ever removed.

## Work

1. **You (Google Cloud, once):** in the project used for sign-in, enable the **Google Drive API**; add the scope to the consent screen; create an **Android** OAuth client for `in.spentonline.app` with the release key's SHA-1 (and, later, the Play App Signing SHA-1).
2. **App:** add `play-services-auth` for the consent request; a small Drive client over the existing HTTP library (create folder, upload, list, download, delete); a WorkManager job; settings on the phone; the Backup & restore card.
3. **Server:** nothing. The app already reads the backup JSON from it.
4. **Restore:** list the files, pick one, confirm, then use the existing restore.
5. **Privacy:** the app and website policy and the Play data safety form must say that a copy goes to the person's own Google Drive.

## Cases to handle

- Access removed in the Google account: stop, say so once, offer to reconnect.
- Offline or Drive full: retry later; show the real last-success date.
- Signed out of Spent or account deleted: stop the job and forget the folder. Files already in Drive stay, and the person is told.
- A different Spent account on the same phone: never write into another account's folder (folder remembered per account).
- Nothing changed since the last run: skip.

## Decisions for the owner

1. How often by default? (suggested: weekly)
2. Protect the file with a password? Safer in Drive, but a forgotten password means the backup cannot be opened. (suggested: no for the first version)
3. Keep the "choose a folder on this phone" question as well? With Drive backup it may be one question too many.

## To check during setup

Whether Google asks for brand verification of the consent screen before others can use it.
