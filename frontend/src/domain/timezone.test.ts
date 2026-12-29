import { describe, expect, it } from 'vitest';
import {
  addDaysToDateKey,
  addMonthsToDateKey,
  formatLocalDateBr,
  formatTimeInZone,
  getZonedParts,
  startOfWeekDateKey,
  zonedLocalToUtcIso,
} from './timezone';

describe('timezone conversions (UTC <-> IANA)', () => {
  it('converts America/Sao_Paulo local time to UTC and back without day drift', () => {
    const utc = zonedLocalToUtcIso('2026-06-15', 19, 30, 'America/Sao_Paulo');
    expect(utc).toBe('2026-06-15T22:30:00.000Z');
    expect(formatTimeInZone(utc, 'America/Sao_Paulo')).toBe('19:30');
  });

  it('handles DST offset correctly for Europe/London in summer (BST +01:00)', () => {
    const utcSummer = zonedLocalToUtcIso('2026-06-15', 15, 0, 'Europe/London');
    expect(utcSummer).toBe('2026-06-15T14:00:00.000Z');
    expect(formatTimeInZone(utcSummer, 'Europe/London')).toBe('15:00');
  });

  it('handles day rollover across UTC midnight accurately', () => {
    const utc = '2026-06-16T01:30:00.000Z';
    const sp = getZonedParts(utc, 'America/Sao_Paulo');
    expect(sp.dateKey).toBe('2026-06-15');
    expect(sp.hour).toBe(22);
    expect(sp.minute).toBe(30);
  });

  it('computes Monday start of week consistently', () => {
    expect(startOfWeekDateKey('2026-06-17')).toBe('2026-06-15'); // Wednesday -> Monday
    expect(startOfWeekDateKey('2026-06-21')).toBe('2026-06-15'); // Sunday -> Monday
    expect(addDaysToDateKey('2026-06-30', 1)).toBe('2026-07-01');
  });

  it('adds calendar months accurately with end-of-month clamping (QA-17)', () => {
    expect(addMonthsToDateKey('2026-01-31', 1)).toBe('2026-02-28');
    expect(addMonthsToDateKey('2024-01-31', 1)).toBe('2024-02-29');
    expect(addMonthsToDateKey('2026-03-15', -1)).toBe('2026-02-15');
    expect(addMonthsToDateKey('2026-12-10', 1)).toBe('2027-01-10');
  });

  it('formats YYYY-MM-DD local dates as DD/MM/YYYY (QA-21)', () => {
    expect(formatLocalDateBr('2026-06-05')).toBe('05/06/2026');
    expect(formatLocalDateBr('2026-12-31T23:59:00Z')).toBe('31/12/2026');
  });
});
