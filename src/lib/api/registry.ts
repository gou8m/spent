import { prisma } from "@/lib/db";
import { publicUser } from "@/lib/api/user";
import { isUserVerified } from "@/lib/verified";
import { getCurrentUser } from "@/lib/data/user";
import { getAccounts } from "@/lib/data/accounts";
import { getRunningBalances } from "@/lib/balances";
import { getCategories, getCategoryMonthTotals, getCategoryUsageCounts } from "@/lib/data/categories";
import { getTags } from "@/lib/data/tags";
import { getOpenLoans, getLoans } from "@/lib/data/loans";
import { getGoalReserves } from "@/lib/data/goal-reserves";
import { getNotifications } from "@/lib/data/notifications";
import { getDashboardData } from "@/lib/data/dashboard";
import { getBudgets } from "@/lib/data/budgets";
import { getGoals } from "@/lib/data/goals";
import { getDueConfirmations, getRecurringTransactions } from "@/lib/data/recurring";
import { getCalendarAgenda, getCalendarMonth } from "@/lib/data/calendar";
import { getParties, getPartyThread } from "@/lib/data/parties";
import { getGroup, getGroups } from "@/lib/data/split";
import { getLoanRates } from "@/lib/data/loan-rates";
import { wrappedCard, wrappedStory } from "@/lib/wrapped-data";
import { getTransactions, getTransactionTotals, type TransactionFilters } from "@/lib/data/transactions";
import {
  getAccountAnalysis,
  getCategoryBreakdown,
  getMonthlyTrend,
  getNetWorthHistory,
  getSpendingTrend,
  REPORT_PRESETS,
  resolveDateRange,
  type ReportPreset,
} from "@/lib/data/reports";
import { getTransactionAction } from "@/actions/transactions";
import { getAccountActivityAction } from "@/actions/accounts";
import { getBudgetTransactionsAction } from "@/actions/budgets";
import { getCategoryInsightsAction, getSuggestedCategoriesAction } from "@/actions/categories";
import { getGoalContributionsAction } from "@/actions/goals";
import { exportUserBackup } from "@/lib/backup";

import * as transactionActions from "@/actions/transactions";
import * as accountActions from "@/actions/accounts";
import * as accountDeletionActions from "@/actions/account-deletion";
import * as budgetActions from "@/actions/budgets";
import * as categoryActions from "@/actions/categories";
import * as goalActions from "@/actions/goals";
import * as recurringActions from "@/actions/recurring";
import * as loanActions from "@/actions/loans";
import * as profileActions from "@/actions/profile";
import * as backupActions from "@/actions/backup";
import * as exchangeActions from "@/actions/exchange-rate";
import * as partyActions from "@/actions/parties";
import * as splitActions from "@/actions/split";
import * as importActions from "@/actions/import";
import * as pushActions from "@/actions/push";

/** JSON has no dates: any ISO date-time string in the arguments becomes a real Date, which is what the
 * website's server actions expect when they are called from its own forms. */
const ISO = /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(\.\d+)?Z$/;
export function reviveDates<T>(value: T): T {
  if (typeof value === "string") return (ISO.test(value) ? new Date(value) : value) as T;
  if (Array.isArray(value)) return value.map(reviveDates) as T;
  if (value && typeof value === "object") {
    return Object.fromEntries(Object.entries(value as Record<string, unknown>).map(([k, v]) => [k, reviveDates(v)])) as T;
  }
  return value;
}

type Args = Record<string, any>; // eslint-disable-line @typescript-eslint/no-explicit-any
type Query = (userId: string, args: Args) => Promise<unknown>;

async function loadUser(userId: string) {
  return getCurrentUser(userId);
}

function toFilters(args: Args): TransactionFilters {
  const f = { ...args } as TransactionFilters;
  if (f.dateFrom) f.dateFrom = new Date(f.dateFrom);
  if (f.dateTo) f.dateTo = new Date(f.dateTo);
  return f;
}

/** Everything the app needs at start-up in one round trip (the website's app shell, as JSON). */
async function bootstrap(userId: string) {
  const user = await loadUser(userId);
  const [accounts, expenseRaw, incomeRaw, expenseUsage, incomeUsage, openLentLoans, openBorrowedLoans, tags, goalReserves] = await Promise.all([
    getAccounts(userId),
    getCategories(userId, "EXPENSE"),
    getCategories(userId, "INCOME"),
    getCategoryUsageCounts(userId, "EXPENSE"),
    getCategoryUsageCounts(userId, "INCOME"),
    getOpenLoans(userId, "LENT"),
    getOpenLoans(userId, "BORROWED"),
    getTags(userId),
    getGoalReserves(userId),
  ]);
  const notifications = await getNotifications(
    userId,
    user.currency,
    {
      notifyBills: user.notifyBills,
      notifyBudgets: user.notifyBudgets,
      notifyGoals: user.notifyGoals,
      notifyHolidays: user.notifyHolidays,
      notifyLoans: user.notifyLoans,
    },
    user.readNotificationIds,
  ).catch(() => []);
  const verified = await isUserVerified(user.id, user.email).catch(() => false);
  return {
    user: { ...publicUser(user), verified },
    accounts,
    expenseCategories: expenseRaw.map((c) => ({ ...c, usageCount: expenseUsage[c.id] ?? 0 })),
    incomeCategories: incomeRaw.map((c) => ({ ...c, usageCount: incomeUsage[c.id] ?? 0 })),
    tags,
    openLentLoans,
    openBorrowedLoans,
    goalReserves,
    notifications,
  };
}

/** Read-only calls. Each takes the signed-in user's id plus a JSON arguments object. */
export const QUERIES: Record<string, Query> = {
  // The Home card: whether Wrapped is showing, and this person's private link to it.
  wrapped: (userId) => wrappedCard(userId),
  wrappedStory: (userId) => wrappedStory(userId),
  bootstrap: (userId) => bootstrap(userId),
  me: async (userId) => {
    const user = await loadUser(userId);
    return { ...publicUser(user), verified: await isUserVerified(user.id, user.email).catch(() => false) };
  },
  dashboard: async (userId) => getDashboardData(userId, (await loadUser(userId)).currency),
  transactions: (userId, a) => getTransactions(userId, toFilters(a)),
  runningBalances: (userId) => getRunningBalances(userId),
  transaction: (_u, a) => getTransactionAction(String(a.id)),
  transactionTotals: async (userId, a) => getTransactionTotals(userId, toFilters(a), a.currency ?? (await loadUser(userId)).currency),
  accounts: (userId, a) => getAccounts(userId, { includeArchived: !!a.includeArchived }),
  accountActivity: (_u, a) => getAccountActivityAction(String(a.id)),
  categories: async (userId) => {
    const user = await loadUser(userId);
    const [all, monthTotals, expenseUsage, incomeUsage] = await Promise.all([
      getCategories(userId, undefined, { includeArchived: true }),
      getCategoryMonthTotals(userId, user.currency),
      getCategoryUsageCounts(userId, "EXPENSE"),
      getCategoryUsageCounts(userId, "INCOME"),
    ]);
    return { categories: all, monthTotals, usage: { ...expenseUsage, ...incomeUsage } };
  },
  categoryInsights: (_u, a) => getCategoryInsightsAction(String(a.id)),
  suggestedCategories: () => getSuggestedCategoriesAction(),
  tags: (userId) => getTags(userId),
  budgets: async (userId, a) => {
    const referenceDate = typeof a.month === "string" && /^\d{4}-\d{2}$/.test(a.month) ? new Date(`${a.month}-01T00:00:00`) : undefined;
    return getBudgets(userId, (await loadUser(userId)).currency, { includeArchived: true, referenceDate });
  },
  budgetTransactions: (_u, a) => getBudgetTransactionsAction(String(a.id), new Date(a.periodStart), new Date(a.periodEnd), String(a.currency)),
  goals: async (userId) => getGoals(userId, (await loadUser(userId)).currency, { includeArchived: true }),
  goalContributions: (_u, a) => getGoalContributionsAction(String(a.id)),
  recurring: async (userId) => ({
    rules: await getRecurringTransactions(userId),
    due: await getDueConfirmations(userId),
  }),
  calendarMonth: async (userId, a) => getCalendarMonth(userId, (await loadUser(userId)).currency, String(a.month)),
  calendarAgenda: async (userId) => getCalendarAgenda(userId, (await loadUser(userId)).currency),
  loans: async (userId) => {
    const user = await loadUser(userId);
    const loans = await getLoans(userId);
    return { loans, rates: await getLoanRates(loans.filter((l) => l.state.status === "OPEN"), user.currency) };
  },
  parties: async (userId) => getParties(userId, (await loadUser(userId)).currency),
  partyThread: async (userId, a) => getPartyThread(userId, String(a.key), (await loadUser(userId)).currency),
  groups: (userId) => getGroups(userId),
  group: (userId, a) => getGroup(userId, String(a.id)),
  notifications: async (userId) => {
    const user = await loadUser(userId);
    return getNotifications(
      userId,
      user.currency,
      {
        notifyBills: user.notifyBills,
        notifyBudgets: user.notifyBudgets,
        notifyGoals: user.notifyGoals,
          notifyHolidays: user.notifyHolidays,
        notifyLoans: user.notifyLoans,
      },
      user.readNotificationIds,
    );
  },
  reports: async (userId, a) => {
    const user = await loadUser(userId);
    const preset: ReportPreset = REPORT_PRESETS.includes(a.preset) ? a.preset : "thisMonth";
    const range = resolveDateRange(preset, new Date(), { from: a.from, to: a.to });
    const [expense, income, monthlyTrend, netWorth, spending, accountsAnalysis] = await Promise.all([
      getCategoryBreakdown(userId, user.currency, range, "EXPENSE"),
      getCategoryBreakdown(userId, user.currency, range, "INCOME"),
      getMonthlyTrend(userId, user.currency),
      getNetWorthHistory(userId, user.currency, 6),
      getSpendingTrend(userId, user.currency, range),
      getAccountAnalysis(userId, user.currency, range),
    ]);
    return { preset, range, expense, income, monthlyTrend, netWorth, spending, accountsAnalysis };
  },
  backup: async (userId) => {
    const data = await exportUserBackup(userId);
    await prisma.user.update({ where: { id: userId }, data: { lastBackupAt: new Date() } }).catch(() => {});
    return data;
  },
};

type Action = (...args: any[]) => Promise<unknown>; // eslint-disable-line @typescript-eslint/no-explicit-any

function pick(mod: Record<string, unknown>, names: string[]): Record<string, Action> {
  return Object.fromEntries(names.map((n) => [n, mod[n] as Action]));
}

/** Writes: the website's own server actions, called by name with their arguments as a JSON array. */
export const ACTIONS: Record<string, Action> = {
  ...pick(pushActions, ["registerPushDeviceAction", "unregisterPushDeviceAction"]),
  ...pick(importActions, ["previewImportAction", "commitImportAction"]),
  ...pick(transactionActions, [
    "createTransactionAction",
    "updateTransactionAction",
    "deleteTransactionAction",
    "upsertTagAction",
    "lookupPayeeCategoryAction",
    "countFilteredTransactionsAction",
  ]),
  ...pick(accountActions, ["createAccountAction", "updateAccountAction", "setAccountArchivedAction", "reorderAccountsAction", "deleteAccountAction"]),
  ...pick(budgetActions, ["createBudgetAction", "updateBudgetAction", "archiveBudgetAction", "restoreBudgetAction", "deleteBudgetAction", "getBudgetImpactAction"]),
  ...pick(categoryActions, [
    "createCategoryAction",
    "updateCategoryAction",
    "deleteCategoryAction",
    "setCategoryArchivedAction",
    "mergeCategoryAction",
    "moveCategoryAction",
    "addSuggestedCategoriesAction",
  ]),
  ...pick(goalActions, ["createGoalAction", "updateGoalAction", "setGoalStatusAction", "deleteGoalAction", "contributeToGoalAction"]),
  ...pick(recurringActions, ["createRecurringAction", "updateRecurringAction", "setRecurringActiveAction", "deleteRecurringAction", "lookupRecurringHintAction", "confirmRecurringOccurrenceAction"]),
  ...pick(loanActions, [
    "settleLoanAction",
    "updateLoanTermsAction",
    "createStandaloneLoanAction",
    "recordLoanPaymentAction",
    "deleteLoanPaymentAction",
    "deleteStandaloneLoanAction",
  ]),
  ...pick(partyActions, ["setPartyPrefsAction", "mergePartiesAction", "unmergePartyAction", "markAllSquareAction"]),
  ...pick(splitActions, [
    "createGroupAction",
    "renameGroupAction",
    "setGroupArchivedAction",
    "deleteGroupAction",
    "addMemberAction",
    "removeMemberAction",
    "createExpenseAction",
    "updateExpenseAction",
    "deleteExpenseAction",
    "createSettlementAction",
    "deleteSettlementAction",
    "getSplitContextAction",
  ]),
  ...pick(profileActions, [
    "updateNameAction",
    "updateBirthdayAction",
    "updatePhoneAction",
    "updateAvatarPresetAction",
    "updateNotificationPrefsAction",
    "markNotificationsReadAction",
    "updateCurrencyAction",
    "changePasswordAction",
    "requestEmailChangeAction",
    "cancelEmailChangeAction",
  ]),
  ...pick(backupActions, ["restoreBackupAction", "clearAllDataAction"]),
  ...pick(accountDeletionActions, ["deleteMyAccountAction"]),
  ...pick(exchangeActions, ["getExchangeRateAction"]),
};
