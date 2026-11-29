"use server";

import { signIn, signOut } from "@/auth";

export async function signOutAction() {
  await signOut({ redirectTo: "/login" });
}

/** Ends the session without redirecting (the "session ended" page uses it so a stale or orphaned sign-in can never trap anyone). */
export async function clearSessionAction() {
  await signOut({ redirect: false });
}

export async function signInWithGoogleAction() {
  await signIn("google", { redirectTo: "/dashboard" });
}
