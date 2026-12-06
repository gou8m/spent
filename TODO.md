# Open work

Finished plans and the long history are in [docs/archive](docs/archive).

## Needs the owner
- [ ] Rotate the Firebase service-account key, update `FIREBASE_SERVICE_ACCOUNT` in Vercel, delete the old key.
- [ ] Check `CRON_SECRET` is set in Vercel (the daily job refuses to run without it).
- [ ] Add the Resend webhook (`/api/webhooks/resend`, events: delivered, delayed, bounced, complained) and set `RESEND_WEBHOOK_SECRET`, so the dashboard shows delivery and bounces.
- [ ] Google Play: store listing, data-safety and account-deletion forms, then upload the AAB. Add the Play App Signing SHA-1 to Google Cloud.
- [ ] Google consent screen verification (if Google asks), so any user can turn on Drive backup.
- [ ] Try Drive backup, restore and the 30-day deletion on a real phone.

## Later
- [ ] Loans, People and Groups merged into one "Money with people" area (needs a design first).
- [ ] Holiday alerts off by default (database default and a deploy).
- [ ] Undo after save; styled in-app update prompt.
- [ ] Optional email alert to the owner when the admin dashboard is signed in to or fails.

## Done recently
Porcelain app 4.2.1, one-page website, Drive backup, 30-day account deletion, new account emails and the new-look announcement, email log, private admin dashboard (secret link, password, authenticator code, Excel export), retired web app removed, repository tidied.
