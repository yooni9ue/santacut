export type AdsCohort = "ads_on" | "ads_off";

const COHORT_KEY = "santacut_ads_cohort_v1";

export const adsenseClient = /^ca-pub-\d{16}$/.test(process.env.NEXT_PUBLIC_ADSENSE_CLIENT ?? "")
  ? process.env.NEXT_PUBLIC_ADSENSE_CLIENT
  : undefined;

export const adsenseSlot = /^\d+$/.test(process.env.NEXT_PUBLIC_ADSENSE_SLOT ?? "")
  ? process.env.NEXT_PUBLIC_ADSENSE_SLOT
  : undefined;

export function initialAdsCohort(search: string, random: number): AdsCohort {
  const medium = new URLSearchParams(search).get("utm_medium")?.toLowerCase();
  return medium === "paid_social" || random >= 0.5 ? "ads_off" : "ads_on";
}

export function getAdsCohort(): AdsCohort {
  try {
    const stored = window.localStorage.getItem(COHORT_KEY);
    if (stored === "ads_on" || stored === "ads_off") return stored;
    const random = window.crypto.getRandomValues(new Uint32Array(1))[0] / 2 ** 32;
    const cohort = initialAdsCohort(window.location.search, random);
    window.localStorage.setItem(COHORT_KEY, cohort);
    return cohort;
  } catch {
    // A browser that blocks storage cannot guarantee the paid-traffic rule.
    return "ads_off";
  }
}
