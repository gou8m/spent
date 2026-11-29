import type { Metadata } from "next";
import { auth } from "@/auth";
import { GetStartedSlides } from "@/components/get-started/get-started-slides";

export const metadata: Metadata = {
  title: "Get started with Spent",
  description: "How Spent works: no permissions, no bank login. You add your accounts and every transaction yourself.",
};

/** The walk-through for new visitors (ending in sign up) and for people already signed in (ending back in Settings). */
export default async function GetStartedPage() {
  const session = await auth();
  return <GetStartedSlides signedIn={!!session?.user?.id} />;
}
