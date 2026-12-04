// Report filters retain seconds so a fresh completed shipment can be included
// without choosing a future cutoff or rounding the backend's half-open interval.
export const bangkokReportInput = (instant: string) =>
  new Date(new Date(instant).getTime() + 7 * 3600_000).toISOString().slice(0, 19).replace(/:00$/, '');

export function reportUtc(local: string) {
  if (!/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(?::\d{2})?$/.test(local)) throw new RangeError('Invalid Bangkok report time');
  return new Date(local + (local.length === 16 ? ':00' : '') + '+07:00').toISOString();
}
