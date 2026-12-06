import Link from "next/link";
import { BackHeader } from "@/components/layout/back-header";
import { LegalPageFooter } from "@/components/legal-page-footer";
import { SUPPORT_EMAIL } from "@/lib/constants";

const LAST_UPDATED = "December 6, 2026";

export default function TermsPage() {
  return (
    <main className="mx-auto max-w-2xl px-5 pb-12 pt-7 sm:px-6">
      <BackHeader href="/login" title="Terms of Service" />
      <p className="mt-3.5 text-[0.8125rem] text-text-secondary">Last updated {LAST_UPDATED}</p>

      <div className="mt-4.5 space-y-5 text-sm leading-relaxed text-text-primary">
        <p>Spent (&ldquo;the app,&rdquo; &ldquo;we,&rdquo; &ldquo;us&rdquo;) is a personal finance tracker: you manually record accounts, transactions, categories, budgets, goals, recurring bills, and loans so you can see where your money goes. By creating an account or using Spent in the Android app, you agree to these terms.</p>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">What Spent is (and isn&apos;t)</h2>
          <p className="mt-2">Spent does not connect to your bank, card, or brokerage accounts, and it does not move, hold, or have access to your actual money. Every account balance and transaction in the app is something you (or a backup file you restore) entered by hand. Currency conversion figures shown for cross-currency transfers use a third-party exchange-rate feed for reference only and are not guaranteed to match the rate your bank or card issuer actually applies.</p>
          <p className="mt-2">Reminders, budget warnings, spending summaries, and category suggestions are calculated from the data you entered and shown inside the app. They are conveniences, not guarantees: a missing reminder does not make a bill any less due.</p>
          <p className="mt-2">Nothing in Spent is financial, investment, tax, or legal advice — it&apos;s a record-keeping tool. Decisions you make based on what you enter or see in the app are your own responsibility.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">The Android app</h2>
          <p className="mt-2">Spent is an Android app, installed from our website or from Google Play. These terms apply to the app and to our website. The app keeps a few things on your phone: a sign-in token protected by the Android Keystore, a local copy of your own data so it opens quickly and works without a connection, and a queue of entries you saved while offline, which are sent when you are back online. It also offers an optional App lock, which uses your phone&apos;s fingerprint, face or screen lock, optional alerts on your phone (sent through Google&apos;s Firebase Cloud Messaging), and an optional backup folder. Alerts are a convenience: whether and when one arrives depends on your phone and on Google&apos;s service, so a missing alert does not make a bill any less due. Our <Link href="/privacy" className="text-accent-text hover:underline">Privacy Policy</Link> explains each of these.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Your account</h2>
          <p className="mt-2">You&apos;re responsible for keeping your password confidential and for anything that happens under your account. Give us an email address you actually control — some features (verification, password reset, security notices) depend on it. You can sign in with a password or with Google. One account per person, and you must be at least 18.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Acceptable use</h2>
          <p className="mt-2">Using Spent to do anything unlawful, to disrupt the service, or to access data that isn&apos;t yours is not allowed — see our <Link href="/acceptable-use" className="text-accent-text hover:underline">Acceptable Use Policy</Link> for specifics. We can suspend or terminate an account that violates it.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Your data</h2>
          <p className="mt-2">You own the financial data you enter. We don&apos;t claim any rights to it beyond what&apos;s needed to run the app and provide support. You can download a full backup of your data at any time from Settings &rarr; Backup &amp; restore, clear all of it from the same page, and delete your account yourself from Settings &rarr; Delete account in the Android app — see our <Link href="/privacy" className="text-accent-text hover:underline">Privacy Policy</Link>.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Statements and exports</h2>
          <p className="mt-2">From Settings &rarr; Data you can download a PDF statement for a period you choose. It is generated on request from the transactions you entered and carries your name and email, so treat it like any personal financial document. It is a personal record made by you, <strong className="text-text-primary">not an official bank, tax, or lender-issued statement</strong>, and you must not present it as one. We do not keep a copy of statements we generate.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">No warranty, limited liability</h2>
          <p className="mt-2">Spent is provided &ldquo;as is,&rdquo; without warranty of any kind, and without a guaranteed uptime. To the extent the law allows, we&apos;re not liable for indirect, incidental, or consequential damages arising from your use of the app — including decisions made based on data you entered incorrectly or a service interruption.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Ending your use</h2>
          <p className="mt-2">You can stop using Spent at any time. To delete your account, go to Settings &rarr; Delete account in the Android app, and type your email to confirm. Your account closes at once and your sign-ins end. We keep your data for 30 days in case you change your mind; sign in within that time to restore it, or choose Delete now to remove it immediately. After 30 days everything is removed permanently and cannot be recovered. Backups and statements you downloaded, and copies in your own Google Drive, stay with you. If you can&apos;t sign in, email <a href={`mailto:${SUPPORT_EMAIL}`} className="text-accent-text hover:underline">{SUPPORT_EMAIL}</a> and ask us to delete your account.</p>
          <p className="mt-2">We may suspend or end access for serious or repeated breaches of these terms, and we will give notice where that is practical. We may also change or retire features as the app evolves, and will try to give you time to export your data first.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Changes</h2>
          <p className="mt-2">We may update these terms as the app changes. Material changes will update the date above; continuing to use Spent after that means you accept the revised terms.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Contact</h2>
          <p className="mt-2">Questions about these terms: <a href={`mailto:${SUPPORT_EMAIL}`} className="text-accent-text hover:underline">{SUPPORT_EMAIL}</a>.</p>
        </section>
      </div>

      <LegalPageFooter current="/terms" />
    </main>
  );
}
