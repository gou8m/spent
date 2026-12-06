## What changed and why

## How to check it

## Checklist
- [ ] `npx tsc --noEmit`, `npm run lint` and `npm test` pass (and, for app changes, `./gradlew testDebugUnitTest lintDebug`)
- [ ] Works in light and dark mode and at large font sizes
- [ ] Money stays in integer minor units; server actions validate with Zod
- [ ] Database changes are additive migrations
- [ ] Screenshots attached for anything visual
