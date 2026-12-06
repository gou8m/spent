# Security policy

Spent. handles personal financial records, so security reports are taken seriously.

## Reporting a vulnerability

**Please do not open a public issue for a security problem.**

Email **help@spentonline.in** with:

- what you found and where (the endpoint, screen or file),
- steps to reproduce it,
- the impact you think it has.

You will get an acknowledgement as soon as possible, and I will keep you updated while it is fixed. Please give a reasonable time to fix the issue before sharing details publicly.

## Scope

In scope: the Android app, the server behind `spentonline.in` (the `/api/v1` API, sign-in, account deletion and emails), and the code in this repository, including access to other people's data.

Out of scope: social engineering, denial-of-service, and issues in third-party services (Supabase, Vercel, Resend, Google, Firebase) that should be reported to them.

## Supported versions

Only the latest release of the app and the latest deployed server are supported.
