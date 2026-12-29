import { describe, expect, it } from 'vitest';
import { evaluateSchedulingConflicts } from './conflictEngine';
import type { EnrollmentContract, Lesson, Student } from './models';

const baseStudent: Student = {
  id: 'st-1',
  fullName: 'Ana Silva',
  email: 'ana@test.com',
  phone: null,
  cefrLevel: 'B2',
  learningGoal: 'BUSINESS',
  timezone: 'America/Sao_Paulo',
  preferredChannel: 'MEET',
  status: 'ACTIVE',
  createdAt: '2026-06-01T00:00:00Z',
  updatedAt: '2026-06-01T00:00:00Z',
};

const baseLesson: Lesson = {
  id: 'ls-1',
  studentId: 'st-2',
  classGroupId: null,
  contractId: null,
  scheduledStartUtc: '2026-06-15T13:00:00.000Z', // 10:00 SP
  scheduledEndUtc: '2026-06-15T14:00:00.000Z',   // 11:00 SP
  channel: 'MEET',
  meetingUrl: null,
  status: 'SCHEDULED',
  attendanceStatus: 'PENDING',
  postLessonSummary: null,
  recurrenceSeriesId: null,
  creditConsumed: true,
};

const emptyContract: EnrollmentContract = {
  id: 'ct-1',
  studentId: 'st-1',
  type: 'CREDIT_PACKAGE',
  totalCredits: 4,
  remainingCredits: 0,
  priceAmount: 400,
  currency: 'BRL',
  billingDayOfMonth: null,
  validFrom: '2026-06-01T00:00:00Z',
  validUntil: null,
  status: 'ACTIVE',
  createdAt: '2026-06-01T00:00:00Z',
};

describe('evaluateSchedulingConflicts', () => {
  it('flags overlapping active lesson as hard error', () => {
    const res = evaluateSchedulingConflicts({
      lessonId: 'ls-moving',
      student: baseStudent,
      activeContracts: [],
      allLessons: [baseLesson],
      originalStartUtc: '2026-06-18T13:00:00.000Z',
      targetStartUtc: '2026-06-15T13:30:00.000Z',
      targetEndUtc: '2026-06-15T14:30:00.000Z',
      teacherTimeZone: 'America/Sao_Paulo',
      now: new Date('2026-06-10T12:00:00Z'),
    });

    expect(res.hasHardConflict).toBe(true);
    expect(res.severity).toBe('error');
    expect(res.items.some((i) => i.code === 'TIME_SLOT_CONFLICT')).toBe(true);
  });

  it('flags outside teacher working hours as warning', () => {
    const res = evaluateSchedulingConflicts({
      student: baseStudent,
      activeContracts: [],
      allLessons: [],
      originalStartUtc: '2026-06-18T13:00:00.000Z',
      targetStartUtc: '2026-06-15T01:00:00.000Z', // 22:00 SP (previous day)
      targetEndUtc: '2026-06-15T02:00:00.000Z',
      teacherTimeZone: 'America/Sao_Paulo',
      now: new Date('2026-06-10T12:00:00Z'),
    });

    expect(res.hasHardConflict).toBe(false);
    expect(res.severity).toBe('warning');
    expect(res.items.some((i) => i.code === 'OUTSIDE_WORKING_HOURS')).toBe(true);
  });

  it('requires override when rescheduling less than 24h before original lesson', () => {
    const res = evaluateSchedulingConflicts({
      lessonId: 'ls-soon',
      student: baseStudent,
      activeContracts: [],
      allLessons: [],
      originalStartUtc: '2026-06-10T20:00:00.000Z',
      targetStartUtc: '2026-06-12T15:00:00.000Z',
      targetEndUtc: '2026-06-12T16:00:00.000Z',
      teacherTimeZone: 'America/Sao_Paulo',
      now: new Date('2026-06-10T12:00:00Z'),
    });

    expect(res.requiresOverride).toBe(true);
    expect(res.items.some((i) => i.code === 'OUT_OF_POLICY_NOTICE')).toBe(true);
  });

  it('blocks new lesson scheduling when credits are exhausted', () => {
    const res = evaluateSchedulingConflicts({
      student: baseStudent,
      activeContracts: [emptyContract],
      allLessons: [],
      targetStartUtc: '2026-06-15T15:00:00.000Z',
      targetEndUtc: '2026-06-15T16:00:00.000Z',
      teacherTimeZone: 'America/Sao_Paulo',
      now: new Date('2026-06-10T12:00:00Z'),
      isNewLesson: true,
    });

    expect(res.hasHardConflict).toBe(true);
    expect(res.items.some((i) => i.code === 'INSUFFICIENT_CREDITS')).toBe(true);
  });
});
