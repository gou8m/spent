"use client";

import { useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { toast } from "sonner";
import { Trash2 } from "lucide-react";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { deleteMyAccountAction } from "@/actions/account-deletion";
import { clearSessionAction } from "@/actions/session";

/** A quiet "Delete account" link under Sign out; it opens a dialog that asks for the email before anything is removed. */
export function DeleteAccount({ email }: { email: string }) {
  const router = useRouter();
  const [open, setOpen] = useState(false);
  const [isDeleting, setIsDeleting] = useState(false);

  async function handleConfirm() {
    setIsDeleting(true);
    const result = await deleteMyAccountAction({ confirmEmail: email });
    if (result.error) {
      setIsDeleting(false);
      toast.error(result.error);
      return;
    }
    await clearSessionAction();
    toast.success("Your account will be deleted in 30 days");
    router.replace("/login");
    router.refresh();
  }

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen(true)}
        className="mx-auto mt-5 block rounded-full px-4 py-2 text-sm font-semibold text-error transition-opacity hover:opacity-80"
      >
        Delete account
      </button>
      <ConfirmDialog
        open={open}
        onOpenChange={(next) => !isDeleting && setOpen(next)}
        title="Delete your account?"
        icon={<Trash2 size={22} strokeWidth={2} />}
        description={
          <>
            Your account is closed now and everything in it is removed after 30 days. Sign in to the Spent app within 30 days to restore it.{" "}
            <Link href="/import-export" onClick={() => setOpen(false)} className="font-bold text-accent-text underline">
              Download a backup first
            </Link>
          </>
        }
        requireText={{ label: "Type your email to confirm", value: email }}
        confirmLabel="Delete my account"
        destructive
        solid
        isConfirming={isDeleting}
        onConfirm={handleConfirm}
      />
    </>
  );
}
