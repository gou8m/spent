/**
 * What a phone notification says. No amounts and no names: it passes through Google's servers and shows on
 * the lock screen. The details are read in the app. The Android app uses the same words (platform/AlertText.kt).
 */
export const PUSH_KINDS = ["bill:", "confirm:", "budget:", "goal:", "loan:", "holiday:", "birthday:"] as const;

export interface PushText {
  title: string;
  body: string;
}

export function pushText(alert: { id: string; title: string }): PushText {
  const kind = alert.id.slice(0, alert.id.indexOf(":") + 1);
  switch (kind) {
    case "bill:":
      return { title: "Bill due soon", body: "Open Spent to see it." };
    case "confirm:":
      return { title: "An amount needs confirming", body: "Open Spent to enter it." };
    case "budget:":
      return { title: "Budget alert", body: "One of your budgets is nearly used up or over." };
    case "goal:":
      return { title: "Goal almost there", body: "Open Spent to see your progress." };
    case "loan:":
      return { title: "Loan reminder", body: "A repayment date is here or close." };
    case "birthday:":
      return { title: "Happy birthday", body: "Have a lovely day." };
    case "holiday:":
      // The holiday's own title ("Diwali is today") says nothing about the person.
      return { title: alert.title, body: "From Spent." };
    default:
      return { title: "Spent", body: "You have a new reminder." };
  }
}
