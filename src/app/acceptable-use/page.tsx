import Link from "next/link";
import { BackHeader } from "@/components/layout/back-header";
import { LegalPageFooter } from "@/components/legal-page-footer";
import { SUPPORT_EMAIL } from "@/lib/constants";

const LAST_UPDATED = "November 29, 2026";

export default function AcceptableUsePage() {
  return (
    <main className="mx-auto max-w-2xl px-5 pb-12 pt-7 sm:px-6">
      <BackHeader href="/login" title="Acceptable Use Policy" />
      <p className="mt-3.5 text-[0.8125rem] text-text-secondary">Last updated {LAST_UPDATED}</p>

      <div className="mt-4.5 space-y-5 text-sm leading-relaxed text-text-primary">
        <p>Keep it simple: use Spent, on the website or in the Android app, to track your own finances, and don&apos;t use it to harm the service or anyone else. Specifically, don&apos;t:</p>

        <ul className="list-disc space-y-2 pl-5">
          <li>Use Spent for anything unlawful, or to store or process data you don&apos;t have the right to.</li>
          <li>Try to gain unauthorized access to another user&apos;s account or data, or probe/scan the service for vulnerabilities without our permission.</li>
          <li>Disrupt the service — excessive automated requests, scraping, denial-of-service attempts, or anything that degrades it for other users.</li>
                    <li>Misrepresent your identity, or create an account impersonating someone else.</li>
          <li>Present a Spent statement, export, or screenshot as an official bank, lender, tax, or government document, or edit one to mislead anyone.</li>
          <li>Use categories, tags, notes, or names to store content that is illegal, abusive, or harassing.</li>
          <li>Attempt to circumvent rate limits, account restrictions, or other safeguards we put in place.</li>
        </ul>

        <p>
          Spent is meant for personal, individual use — one account per person. If you need something outside these
          bounds (bulk access, integration, research use), contact us first rather than assuming it&apos;s fine.
        </p>

        <p>
          Violating this policy may result in a warning, suspension, or termination of your account, depending on
          severity. See our{" "}
          <Link href="/terms" className="text-accent-text hover:underline">Terms of Service</Link> for the broader
          agreement this sits under.
        </p>

        <p>
          To report abuse or a security concern:{" "}
          <a href={`mailto:${SUPPORT_EMAIL}`} className="text-accent-text hover:underline">{SUPPORT_EMAIL}</a>.
        </p>
      </div>

      <LegalPageFooter current="/acceptable-use" />
    </main>
  );
}
