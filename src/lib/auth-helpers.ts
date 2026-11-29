import type { Session } from "next-auth";
import { auth } from "@/auth";
import { apiUserId } from "@/lib/api/context";

export async function requireUserId(): Promise<string> {
  // A mobile-app request (bearer token) has no cookie session; its user comes from the API context.
  const apiId = apiUserId();
  if (apiId) return apiId;
  const session = await auth();
  if (!session?.user?.id) throw new Error("Unauthorized");
  return session.user.id;
}

export async function requireUser() {
  const apiId = apiUserId();
  if (apiId) return { id: apiId } as NonNullable<Session["user"]>;
  const session = await auth();
  if (!session?.user?.id) throw new Error("Unauthorized");
  return session.user;
}
