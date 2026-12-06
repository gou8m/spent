-- Additive: a 30-day hold before an account is deleted.
ALTER TABLE "User" ADD COLUMN "deletionRequestedAt" TIMESTAMP(3);
ALTER TABLE "User" ADD COLUMN "deletionDueAt" TIMESTAMP(3);
ALTER TABLE "User" ADD COLUMN "deletionReminderAt" TIMESTAMP(3);
CREATE INDEX "User_deletionDueAt_idx" ON "User"("deletionDueAt");
