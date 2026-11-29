import type { User } from "@prisma/client";

/** The parts of a user the app may see. Never include `passwordHash` or token-like fields. */
export function publicUser(user: User) {
  return {
    id: user.id,
    email: user.email,
    name: user.name,
    avatar: user.avatar,
    currency: user.currency,
    currencyChangeCount: user.currencyChangeCount,
    locale: user.locale,
    themePreference: user.themePreference,
    notifyBills: user.notifyBills,
    notifyBudgets: user.notifyBudgets,
    notifyGoals: user.notifyGoals,
    notifySubscriptions: user.notifySubscriptions,
    notifyHolidays: user.notifyHolidays,
    notifyLoans: user.notifyLoans,
    dateOfBirth: user.dateOfBirth,
    dobChangeCount: user.dobChangeCount,
    phone: user.phone,
    emailVerified: user.emailVerified,
    pendingEmail: user.pendingEmail,
    lastBackupAt: user.lastBackupAt,
    createdAt: user.createdAt,
  };
}
