-- Answers to app requests that carried an Idempotency-Key, so a retried offline write is never done twice. Additive only.
CREATE TABLE "ApiRequest" (
    "userId" TEXT NOT NULL,
    "key" TEXT NOT NULL,
    "response" JSONB NOT NULL,
    "createdAt" TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT "ApiRequest_pkey" PRIMARY KEY ("userId","key")
);
CREATE INDEX "ApiRequest_createdAt_idx" ON "ApiRequest"("createdAt");
ALTER TABLE "ApiRequest" ADD CONSTRAINT "ApiRequest_userId_fkey" FOREIGN KEY ("userId") REFERENCES "User"("id") ON DELETE CASCADE ON UPDATE CASCADE;
