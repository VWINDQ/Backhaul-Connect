import { expect, test } from 'vitest';
import { bangkokReportInput, reportUtc } from '../src/features/impact/reportTime';

test('report seconds preserve a real server cutoff across Bangkok and UTC date boundaries', () => {
  expect(bangkokReportInput('2026-12-31T23:59:27.999999Z')).toBe('2027-01-01T06:59:27');
  expect(reportUtc('2027-01-01T06:59:27')).toBe('2026-12-31T23:59:27.000Z');
  expect(reportUtc('2027-01-01T06:59')).toBe('2026-12-31T23:59:00.000Z');
  // Native WebKit datetime-local canonicalizes zero seconds to the minute form.
  expect(bangkokReportInput('2027-01-01T00:00:00.000Z')).toBe('2027-01-01T07:00');
  expect(reportUtc('2027-01-01T07:00')).toBe('2027-01-01T00:00:00.000Z');
});

test('report time rejects malformed values instead of appending duplicate seconds or offsets', () => {
  for (const value of ['', '2026-12-04T20:42:27:00', '2026-12-04T20:42Z', '2026-12-04T20:99:00'])
    expect(() => reportUtc(value)).toThrow(RangeError);
});
