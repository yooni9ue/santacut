/** Exact simulated arrival, formatted in Seoul time for shared results. */
export function formatDeliveryTime(value: string) {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "계산 중";
  const parts = new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", month: "numeric", day: "numeric", hour: "2-digit", minute: "2-digit", hourCycle: "h23" }).formatToParts(date);
  const part = (type: string) => parts.find(item => item.type === type)?.value ?? "";
  return `${Number(part("month"))}월 ${Number(part("day"))}일 ${part("hour")}:${part("minute")}`;
}
