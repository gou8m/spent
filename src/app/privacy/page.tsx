import { BackHeader } from "@/components/layout/back-header";
import { LegalPageFooter } from "@/components/legal-page-footer";
import { SUPPORT_EMAIL } from "@/lib/constants";

const LAST_UPDATED = "December 6, 2026";

export default function PrivacyPage() {
  return (
    <main className="mx-auto max-w-2xl px-5 pb-12 pt-7 sm:px-6">
      <BackHeader href="/login" title="Privacy Policy" />
      <p className="mt-3.5 text-[0.8125rem] text-text-secondary">Last updated {LAST_UPDATED}</p>

      <div className="mt-4.5 space-y-5 text-sm leading-relaxed text-text-primary">
        <p>This explains what Spent collects, why, and who else sees it. We don&apos;t sell your data, and we don&apos;t run ads or analytics trackers in the website or the Android app.</p>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">What we collect</h2>
          <ul className="mt-2 list-disc space-y-1.5 pl-5">
            <li><strong className="text-text-primary">Account info</strong> — name, email address, and password (we store a one-way hash, never the password itself). Also the preset picture you choose for your account.</li>
            <li><strong className="text-text-primary">Date of birth and phone</strong> — Spent is for people aged 18 or over, so we ask your date of birth to confirm that and to send you a birthday wish by email and notification. A phone number is optional. We never share either.</li>
            <li><strong className="text-text-primary">Google sign-in</strong> — if you use &ldquo;Continue with Google&rdquo; instead of a password, we receive your name, email, and whether Google has verified that email. We use them only to sign you in. We never see your Google password.</li>
            <li><strong className="text-text-primary">Financial data you enter</strong> — accounts, transactions (titles, amounts, dates, notes, tags), categories, budgets, goals, recurring bills, shared-expense groups (including the names you type for the people in them, who may never use Spent), and loans (including who they are with and due dates) that you create, or restore from a backup file. This is manually entered by you; Spent has no bank or card integration and doesn&apos;t fetch this from anywhere else.</li>
            <li><strong className="text-text-primary">Preferences</strong> — your primary currency, theme (light/dark and color), notification choices, and which in-app notifications you have already seen.</li>
          </ul>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">The Android app</h2>
          <p className="mt-2">The Android app talks to our servers and collects nothing extra about you. It keeps these things on your phone:</p>
          <ul className="mt-2 list-disc space-y-1.5 pl-5">
            <li><strong className="text-text-primary">Sign-in</strong> — a refresh token that keeps you signed in, encrypted with a key held in the Android Keystore. It is removed when you sign out or delete your account.</li>
            <li><strong className="text-text-primary">A local copy of your data</strong> — the screens you open are saved on your phone so the app opens quickly and works without a connection. It holds only your own data and is cleared when you sign out.</li>
            <li><strong className="text-text-primary">Unsent entries</strong> — transactions you save while offline wait on your phone and are sent when you are back online.</li>
            <li><strong className="text-text-primary">App lock (optional)</strong> — uses your phone&apos;s fingerprint, face or screen lock. The check happens on your phone; your fingerprint, face or PIN never reaches us and never leaves your device.</li>
            <li><strong className="text-text-primary">Backup folder (optional)</strong> — if you choose one, Spent can save backup files into that folder and open them from it. It cannot see anything else on your phone, and you can say no.</li>
            <li><strong className="text-text-primary">Google Drive backup (optional)</strong> — if you turn it on, Spent asks Google for access to files it creates itself (the &quot;drive.file&quot; permission) and saves daily, weekly or monthly backup copies into a folder called Spent in your own Google Drive. Spent cannot see any other file in your Drive. You can turn it off at any time in Backup &amp; restore, or remove the access in your Google account; copies already in your Drive stay yours.</li>
            <li><strong className="text-text-primary">Alerts on your phone (optional)</strong> — if you allow notifications, we send reminders to your phone through Google&apos;s Firebase Cloud Messaging, and the app also checks for them every few hours. We store a device token so messages reach your phone; it is removed when you sign out or turn alerts off. Notifications never contain amounts or names. No analytics are collected.</li>
            <li><strong className="text-text-primary">Report a problem (optional)</strong> — opens an email to our support address with the app and phone details and the last crash, which you can read and change before sending. Nothing is sent automatically.</li>
            <li><strong className="text-text-primary">What the app does not use</strong> — no analytics or advertising SDKs, and no access to your SMS, contacts, location or camera.</li>
          </ul>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">How we use it</h2>
          <p className="mt-2">Solely to run the app for you: showing your data back to you, sending account emails you&apos;ve triggered (email verification, password reset, email-change confirmation), and calculating things like balances, budget progress, reports, in-app reminders, budget warnings, and category suggestions. Reminders are shown inside the app (and, if you turn them on, as notifications sent to your phone, with no amounts or names in them); we do not send SMS or reminder emails. We don&apos;t use your data for advertising, and we don&apos;t build any profile of you beyond what the app needs to function.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Who else sees it</h2>
          <p className="mt-2">A few service providers process data on our behalf, strictly to run the app:</p>
          <ul className="mt-2 list-disc space-y-1.5 pl-5">
            <li><strong className="text-text-primary">Supabase</strong> — hosts our database (in Mumbai, India), where your account and financial data live.</li>
            <li><strong className="text-text-primary">Vercel</strong> — hosts the app itself.</li>
            <li><strong className="text-text-primary">Resend</strong> — delivers our transactional emails (verification, password reset).</li>
            <li><strong className="text-text-primary">Google</strong> — delivers phone notifications (Firebase Cloud Messaging), and signs you in if you choose to sign in with Google.</li>
            <li><strong className="text-text-primary">Frankfurter (ECB exchange rates)</strong> — when you record a transfer between accounts in different currencies, we look up a reference rate by currency code only; no personal or account data is sent.</li>
          </ul>
          <p className="mt-2">We don&apos;t sell or rent your data to anyone, for any reason.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Cookies</h2>
          <p className="mt-2">Spent sets one essential cookie to keep you signed in on the website. Your browser&apos;s local storage also keeps small interface preferences, such as your theme and whether you dismissed the Get started checklist or the first-time guide. For speed, your browser also keeps screens you opened in the last few minutes in its memory (cache), so going back to one is instant; saving anything clears them, and closing the app empties that memory. Neither holds your account password. There are no advertising or analytics cookies, and no cross-site tracking. The Android app does not use cookies; it keeps the sign-in token described above.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Security</h2>
          <p className="mt-2">Passwords are hashed (never stored in plain text), all traffic is encrypted in transit (HTTPS), and access to the database is restricted to the app itself. No system is perfectly secure, but we don&apos;t take shortcuts on the basics.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Your data, your choices</h2>
          <ul className="mt-2 list-disc space-y-1.5 pl-5">
            <li><strong className="text-text-primary">Export</strong> — download a full backup of your data anytime from Settings &rarr; Backup &amp; restore, or a PDF statement for a period you choose from Settings &rarr; Data. Statements are generated on request and we do not store them.</li>
            <li><strong className="text-text-primary">Correct</strong> — edit your name, email, currency, and entries directly in the app.</li>
            <li><strong className="text-text-primary">Clear</strong> — wipe all your financial data yourself from Settings &rarr; Backup &amp; restore &rarr; Clear all data. Your login and settings stay.</li>
            <li><strong className="text-text-primary">Delete</strong> — go to Settings &rarr; Delete account in the Android app, and type your email to confirm. Your account closes at once. After 30 days (or straight away if you choose Delete now) your account and everything in it is permanently removed; within those 30 days you can sign in and restore it. If you can&apos;t sign in, email us at <a href={`mailto:${SUPPORT_EMAIL}`} className="text-accent-text hover:underline">{SUPPORT_EMAIL}</a> and we will delete it for you by hand.</li>
          </ul>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Data retention</h2>
          <p className="mt-2">We keep your data for as long as your account is active. When you delete your account, everything linked to it — accounts, transactions, categories, budgets, goals, recurring bills, loans, people, shared-expense groups, and your sign-ins and tokens — is removed from our production database after a 30-day hold (or at once if you choose Delete now), and you are signed out when you ask. During the hold the data is kept untouched and is not used for anything. Backups and statements you downloaded, and copies in your own Google Drive, stay with you. If you ask us by email instead, we do the same by hand; our own database backups age out on their normal schedule afterward.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Children</h2>
          <p className="mt-2">Spent isn&apos;t directed at children, and we don&apos;t knowingly collect data from anyone under 18.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Changes</h2>
          <p className="mt-2">If this policy changes materially, we&apos;ll update the date above. Continuing to use Spent afterward means you accept the revised policy.</p>
        </section>

        <section>
          <h2 className="text-lg font-bold tracking-tight text-text-primary">Contact</h2>
          <p className="mt-2">Questions, requests, or concerns about your data: <a href={`mailto:${SUPPORT_EMAIL}`} className="text-accent-text hover:underline">{SUPPORT_EMAIL}</a>.</p>
        </section>
      </div>

      <LegalPageFooter current="/privacy" />
    </main>
  );
}
