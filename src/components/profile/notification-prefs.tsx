"use client";

import { useState } from "react";
import { toast } from "sonner";
import { CalendarDays, Handshake, PiggyBank, Receipt, Target, type LucideIcon } from "lucide-react";
import { updateNotificationPrefsAction } from "@/actions/profile";
import { Toggle } from "@/components/ui/toggle";

type Prefs = { notifyBills: boolean; notifyBudgets: boolean; notifyGoals: boolean; notifyHolidays: boolean; notifyLoans: boolean };

const ROWS: { key: keyof Prefs; icon: LucideIcon; label: string; caption: string }[] = [
  { key: "notifyBills", icon: Receipt, label: "Bills", caption: "Due and overdue bills" },
  { key: "notifyBudgets", icon: PiggyBank, label: "Budgets", caption: "Close to or over a limit" },
  { key: "notifyGoals", icon: Target, label: "Goals", caption: "Goal progress and dates" },
  { key: "notifyHolidays", icon: CalendarDays, label: "Holidays", caption: "Festivals and holidays" },
  { key: "notifyLoans", icon: Handshake, label: "Loans", caption: "Repay-by dates" },
];

/** The five alerts as one grouped card of switches, saved the moment each one is flipped. */
export function NotificationPrefs(initial: Prefs) {
  const [prefs, setPrefs] = useState<Prefs>(initial);
  const [pending, setPending] = useState<keyof Prefs | null>(null);

  async function toggle(key: keyof Prefs) {
    const before = prefs;
    const next = { ...prefs, [key]: !prefs[key] };
    setPrefs(next);
    setPending(key);
    const result = await updateNotificationPrefsAction(next);
    setPending(null);
    if (result.error) {
      setPrefs(before); // revert
      toast.error(result.error);
    }
  }

  return (
    <div className="overflow-hidden rounded-[22px] bg-surface-2">
      {ROWS.map(({ key, icon: Icon, label, caption }, i) => (
        <div key={key} className={`flex items-center gap-3.5 px-4 py-3 ${i > 0 ? "border-t border-divider" : ""}`}>
          <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-[13px] bg-surface text-accent">
            <Icon size={20} strokeWidth={2} />
          </span>
          <span className="min-w-0 flex-1">
            <span className="block text-[0.9375rem] font-bold text-text-primary">{label}</span>
            <span className="block text-[0.8125rem] font-medium text-text-secondary">{caption}</span>
          </span>
          <Toggle checked={prefs[key]} onCheckedChange={() => toggle(key)} disabled={pending === key} label={label} />
        </div>
      ))}
    </div>
  );
}

