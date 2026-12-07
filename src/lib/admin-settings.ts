import { prisma } from "@/lib/db";
import { ANDROID_RELEASE } from "@/lib/app-release";

/**
 * Switches the owner changes from the dashboard, kept in the AppSetting table so they take effect without a deploy.
 * Read on every request by the proxy, so each server instance keeps them for 30 seconds.
 */
export interface Maintenance {
  site: boolean;
  app: boolean;
  message: string;
}
export interface Release {
  versionName: string;
  versionCode: number;
  notes: string[];
  apkUrl: string;
}

export const DEFAULT_MAINTENANCE_MESSAGE = "Spent is getting a fresh new look. We will be back very soon.";
const KEYS = { site: "maint_site", app: "maint_app", message: "maint_message", release: "app_release" };
const TTL = 30_000;
let cache: { at: number; maintenance: Maintenance } | null = null;

export async function getMaintenance(fresh = false): Promise<Maintenance> {
  if (!fresh && cache && Date.now() - cache.at < TTL) return cache.maintenance;
  try {
    const rows = await prisma.appSetting.findMany({ where: { key: { in: [KEYS.site, KEYS.app, KEYS.message] } } });
    const v = (k: string) => rows.find((r) => r.key === k)?.value;
    const maintenance = { site: v(KEYS.site) === "on", app: v(KEYS.app) === "on", message: v(KEYS.message) || DEFAULT_MAINTENANCE_MESSAGE };
    cache = { at: Date.now(), maintenance };
    return maintenance;
  } catch {
    // If the setting cannot be read, never lock people out: carry on as normal.
    return cache?.maintenance ?? { site: false, app: false, message: DEFAULT_MAINTENANCE_MESSAGE };
  }
}

export async function setMaintenance(m: Maintenance) {
  const put = (key: string, value: string) => prisma.appSetting.upsert({ where: { key }, create: { key, value }, update: { value } });
  await put(KEYS.site, m.site ? "on" : "off");
  await put(KEYS.app, m.app ? "on" : "off");
  await put(KEYS.message, m.message.slice(0, 300));
  cache = { at: Date.now(), maintenance: m };
}

/** What phones are told when they check for updates: the saved value, or the one built into this release. */
export async function getRelease(): Promise<Release> {
  try {
    const row = await prisma.appSetting.findUnique({ where: { key: KEYS.release } });
    if (row) {
      const r = JSON.parse(row.value) as Partial<Release>;
      if (typeof r.versionName === "string" && typeof r.versionCode === "number" && Array.isArray(r.notes)) {
        return { versionName: r.versionName, versionCode: r.versionCode, notes: r.notes.map(String), apkUrl: ANDROID_RELEASE.apkUrl };
      }
    }
  } catch {
    // fall back to the built-in values below
  }
  return { versionName: ANDROID_RELEASE.versionName, versionCode: ANDROID_RELEASE.versionCode, notes: [...ANDROID_RELEASE.notes], apkUrl: ANDROID_RELEASE.apkUrl };
}

export async function setRelease(r: { versionName: string; versionCode: number; notes: string[] }) {
  const value = JSON.stringify({ versionName: r.versionName, versionCode: r.versionCode, notes: r.notes });
  await prisma.appSetting.upsert({ where: { key: KEYS.release }, create: { key: KEYS.release, value }, update: { value } });
}
