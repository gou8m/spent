# Contributing to Spent.

Thanks for taking an interest. Bug reports, ideas and pull requests are all welcome.

## Reporting a bug or suggesting a feature

Open an [issue](https://github.com/gou8m/spent/issues/new/choose) and pick the matching template. For a bug, the most useful things are the steps to reproduce, what you expected, what happened, and your phone model and Android version. Screenshots help. Please do not post real account data.

Security problems go through [SECURITY.md](SECURITY.md), not a public issue.

## Running it locally

- **Server** (Next.js, `src/`): Node.js 20+ and PostgreSQL. See [Run the server locally](README.md#run-the-server-locally).
- **Android app** (`android-app/`): Android Studio or JDK 17 with the Android SDK. See [android-app/README.md](android-app/README.md).

## Before you open a pull request

1. Branch from `main` (`git checkout -b fix/short-description`).
2. Keep the change focused: one fix or feature per pull request.
3. Run the checks, all of which must pass (the server checks also run on every pull request):
   ```bash
   npx tsc --noEmit
   npm run lint
   npm test
   ```
   For app changes, also run `./gradlew testDebugUnitTest lintDebug` inside `android-app/`.
4. Follow the conventions already in the code:
   - Money is always an **integer in minor units** (cents, paise), never a float. Use `src/lib/money.ts` on the server and the matching helpers in the app.
   - Every server action validates its input with **Zod** and checks that the record belongs to the signed-in user.
   - Database changes are **additive** migrations (new columns and tables only), because every environment shares one database.
   - The app uses the colours and type in `ui/theme` (no hard-coded colours), works in light and dark mode, and is checked at large font sizes.
   - Do not add a dependency for something small; mention it in the pull request if you must.
5. Describe what changed and why, and add screenshots for anything visual.

## Commit messages

Short and in the present tense, for example `Budgets: restore archived budgets`.
