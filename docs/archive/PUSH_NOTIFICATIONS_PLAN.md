# Push notifications with Firebase

Status (2026-12-04): **server live** (commit `1bad861` on `main`, migration applied). Not yet confirmed on a phone.

## What is sent

| Alert | When |
|---|---|
| Budget nearly or fully used, goal almost there | right after the save that crosses the line, and in the morning job |
| Bill due, amount to confirm, loan date | morning job |
| Holiday and birthday wishes | morning job |

Notifications carry **no amounts and no names** (owner's choice). A tap opens the Notifications screen.
The five switches in Preferences, muted people and "mark all read" apply. Each alert is pushed once while it stays true.
"Goal almost there" starts at 90%; a goal that reaches 100% is closed and sends nothing (as in the app today).

## Pieces

- App: `platform/Push.kt`, `platform/AlertText.kt`. Registers only while signed in with alerts allowed; token deleted on sign-out. The 6-hour check stays as a fallback.
- Server: `lib/push.ts`, `lib/fcm.ts`, `lib/push-text.ts`, `actions/push.ts`, `api/cron/push` (02:30 UTC, about 8:00 IST; Vercel Hobby runs it once a day, not to the minute).
- Database: new tables `PushDevice`, `PushSent` (migration `20261204190000_push_notifications`, additive only).
- Settings: `FIREBASE_SERVICE_ACCOUNT` and `CRON_SECRET` in Vercel. `android-app/app/google-services.json` is on the build PC, not in git.

## Still to do

1. Replace the Firebase service account key (it was shared in a chat) and update Vercel, then redeploy so it is picked up.
2. Check `CRON_SECRET` and `FIREBASE_SERVICE_ACCOUNT` exist in Vercel (not checked from here).
3. Test on a phone with 4.0.5 or later: app open, in the background, swiped away, after restart, after sign-out (nothing must arrive), each switch off.
4. Before public release: privacy page and Play data safety form must mention the device token and Google. The app's own privacy text is already updated; the website's is not.
