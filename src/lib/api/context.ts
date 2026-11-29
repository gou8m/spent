import { AsyncLocalStorage } from "node:async_hooks";

/**
 * The signed-in user for a mobile-app API request. The website identifies users by a session cookie
 * (`auth()`); the app sends a bearer token instead. Running a request inside this context lets every
 * existing server action and data function, which all start with `requireUserId()`, work unchanged
 * for app requests, so the website and the app share one set of rules.
 */
const store = new AsyncLocalStorage<{ userId: string }>();

export function runAsApiUser<T>(userId: string, fn: () => Promise<T>): Promise<T> {
  return store.run({ userId }, fn);
}

export function apiUserId(): string | undefined {
  return store.getStore()?.userId;
}
