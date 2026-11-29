import { requireUser } from "@/lib/auth-helpers";
import { getCurrentUser } from "@/lib/data/user";
import { BackHeader } from "@/components/layout/back-header";
import { ThemeSwitch } from "@/components/theme-toggle";
import { CurrencySelector } from "@/components/profile/currency-selector";
import { NotificationPrefs } from "@/components/profile/notification-prefs";

const label = "mb-2.5 mt-6 text-[0.8125rem] font-bold uppercase tracking-wide text-text-secondary";

export default async function PreferencesPage() {
  const sessionUser = await requireUser();
  const user = await getCurrentUser(sessionUser.id);

  return (
    <div className="max-w-2xl">
      <BackHeader href="/profile" title="Preferences" />

      <div className="mt-5">
        <CurrencySelector currency={user.currency} changesUsed={user.currencyChangeCount} variant="row" />
        <p className="mt-2 text-xs leading-snug text-text-secondary">Amounts are not converted. 3 changes in total.</p>
      </div>

      <h2 className={label}>Theme</h2>
      <div className="rounded-[22px] bg-surface-2 p-2">
        <ThemeSwitch />
      </div>

      <h2 className={label}>Alerts</h2>
      <NotificationPrefs
        notifyBills={user.notifyBills}
        notifyBudgets={user.notifyBudgets}
        notifyGoals={user.notifyGoals}
        notifyHolidays={user.notifyHolidays}
        notifyLoans={user.notifyLoans}
      />
    </div>
  );
}
