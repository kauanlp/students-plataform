/**
 * Ponto único de verdade para conversão entre UTC Instant (API) e fuso horário IANA (UI).
 * Evita bugs de DST e virada de dia usando Intl.DateTimeFormat com timeZone explícito.
 */

export interface LocalDateTimeParts {
  year: number;
  month: number; // 1..12
  day: number;   // 1..31
  hour: number;  // 0..23
  minute: number; // 0..59
  dateKey: string; // YYYY-MM-DD
}

export function getZonedParts(utcIso: string | Date, timeZone: string): LocalDateTimeParts {
  const date = typeof utcIso === 'string' ? new Date(utcIso) : utcIso;
  const formatter = new Intl.DateTimeFormat('en-CA', {
    timeZone,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  });

  const parts = formatter.formatToParts(date);
  const read = (type: Intl.DateTimeFormatPartTypes): number => {
    const raw = parts.find((p) => p.type === type)?.value ?? '0';
    return Number.parseInt(raw, 10);
  };

  const year = read('year');
  const month = read('month');
  const day = read('day');
  const rawHour = read('hour');
  const hour = rawHour === 24 ? 0 : rawHour;
  const minute = read('minute');

  const mm = String(month).padStart(2, '0');
  const dd = String(day).padStart(2, '0');

  return { year, month, day, hour, minute, dateKey: `${year}-${mm}-${dd}` };
}

/**
 * Converte data local (YYYY-MM-DD) + hora local (HH:MM) no fuso IANA para ISO UTC Instant.
 * Faz ajuste em dois passos para lidar corretamente com transições de horário de verão (DST).
 */
export function zonedLocalToUtcIso(dateKey: string, hour: number, minute: number, timeZone: string): string {
  const [yStr, mStr, dStr] = dateKey.split('-');
  const year = Number(yStr);
  const month = Number(mStr);
  const day = Number(dStr);

  const guessUtcMs = Date.UTC(year, month - 1, day, hour, minute, 0, 0);
  const offset1 = getTimeZoneOffsetMinutes(new Date(guessUtcMs), timeZone);
  const adjustedMs = guessUtcMs - offset1 * 60_000;
  const offset2 = getTimeZoneOffsetMinutes(new Date(adjustedMs), timeZone);
  const finalMs = offset1 === offset2 ? adjustedMs : guessUtcMs - offset2 * 60_000;

  return new Date(finalMs).toISOString();
}

export function getTimeZoneOffsetMinutes(date: Date, timeZone: string): number {
  const parts = getZonedParts(date, timeZone);
  const asUtc = Date.UTC(parts.year, parts.month - 1, parts.day, parts.hour, parts.minute, 0, 0);
  return Math.round((asUtc - date.getTime()) / 60_000);
}

export function formatTimeInZone(utcIso: string, timeZone: string): string {
  return new Intl.DateTimeFormat('pt-BR', {
    timeZone,
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  }).format(new Date(utcIso));
}

export function formatDateInZone(utcIso: string, timeZone: string): string {
  return new Intl.DateTimeFormat('pt-BR', {
    timeZone,
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  }).format(new Date(utcIso));
}

export function formatDateTimeInZone(utcIso: string, timeZone: string): string {
  return `${formatDateInZone(utcIso, timeZone)} · ${formatTimeInZone(utcIso, timeZone)}`;
}

export function formatDateKeyLabel(dateKey: string, opts?: { weekday?: boolean; monthShort?: boolean }): string {
  const [y, m, d] = dateKey.split('-').map(Number);
  const ref = new Date(Date.UTC(y ?? 2026, (m ?? 1) - 1, d ?? 1, 12, 0, 0));
  return new Intl.DateTimeFormat('pt-BR', {
    timeZone: 'UTC',
    weekday: opts?.weekday ? 'short' : undefined,
    day: 'numeric',
    month: opts?.monthShort ? 'short' : undefined,
  }).format(ref);
}

export function addDaysToDateKey(dateKey: string, days: number): string {
  const [y, m, d] = dateKey.split('-').map(Number);
  const dt = new Date(Date.UTC(y ?? 2026, (m ?? 1) - 1, (d ?? 1) + days, 12, 0, 0));
  const yy = dt.getUTCFullYear();
  const mm = String(dt.getUTCMonth() + 1).padStart(2, '0');
  const dd = String(dt.getUTCDate()).padStart(2, '0');
  return `${yy}-${mm}-${dd}`;
}

export function addMonthsToDateKey(dateKey: string, deltaMonths: number): string {
  const [y, m, d] = dateKey.split('-').map(Number);
  const baseYear = y ?? 2026;
  const baseMonthIndex = (m ?? 1) - 1 + deltaMonths;
  const targetFirst = new Date(Date.UTC(baseYear, baseMonthIndex, 1, 12, 0, 0));
  const targetYear = targetFirst.getUTCFullYear();
  const targetMonthIndex = targetFirst.getUTCMonth();
  const daysInTargetMonth = new Date(Date.UTC(targetYear, targetMonthIndex + 1, 0, 12, 0, 0)).getUTCDate();
  const clampedDay = Math.min(d ?? 1, daysInTargetMonth);
  const mm = String(targetMonthIndex + 1).padStart(2, '0');
  const dd = String(clampedDay).padStart(2, '0');
  return `${targetYear}-${mm}-${dd}`;
}

export function formatLocalDateBr(dateKey: string): string {
  const datePart = dateKey.slice(0, 10);
  const [y, m, d] = datePart.split('-');
  if (!y || !m || !d) return dateKey;
  return `${d.padStart(2, '0')}/${m.padStart(2, '0')}/${y}`;
}

export function dayOfWeekFromDateKey(dateKey: string): number {
  const [y, m, d] = dateKey.split('-').map(Number);
  return new Date(Date.UTC(y ?? 2026, (m ?? 1) - 1, d ?? 1, 12, 0, 0)).getUTCDay();
}

export function startOfWeekDateKey(dateKey: string): string {
  const dow = dayOfWeekFromDateKey(dateKey);
  const diffToMonday = dow === 0 ? -6 : 1 - dow;
  return addDaysToDateKey(dateKey, diffToMonday);
}

export function getMonthGridDateKeys(anchorDateKey: string): { dateKey: string; inMonth: boolean }[] {
  const [y, m] = anchorDateKey.split('-').map(Number);
  const year = y ?? 2026;
  const month = m ?? 1;
  const firstOfMonth = `${year}-${String(month).padStart(2, '0')}-01`;
  const gridStart = startOfWeekDateKey(firstOfMonth);
  const cells: { dateKey: string; inMonth: boolean }[] = [];
  for (let i = 0; i < 42; i++) {
    const dk = addDaysToDateKey(gridStart, i);
    const inMonth = dk.startsWith(`${year}-${String(month).padStart(2, '0')}-`);
    cells.push({ dateKey: dk, inMonth });
  }
  return cells;
}

export function durationMinutesBetween(startUtc: string, endUtc: string): number {
  return Math.max(15, Math.round((new Date(endUtc).getTime() - new Date(startUtc).getTime()) / 60_000));
}

export function formatCurrency(amount: number, currency = 'BRL'): string {
  return new Intl.NumberFormat('pt-BR', {
    style: 'currency',
    currency,
  }).format(amount);
}

export function currentYearMonth(timeZone: string): string {
  const parts = getZonedParts(new Date(), timeZone);
  return `${parts.year}-${String(parts.month).padStart(2, '0')}`;
}
