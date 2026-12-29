import type {
  EnrollmentContract,
  Lesson,
  Student,
  TeacherWorkingHours,
} from './models';
import { DEFAULT_TEACHER_HOURS } from './models';
import { dayOfWeekFromDateKey, getZonedParts } from './timezone';

export type ConflictSeverity = 'ok' | 'warning' | 'error';

export interface ConflictItem {
  code:
    | 'TIME_SLOT_CONFLICT'
    | 'OUTSIDE_WORKING_HOURS'
    | 'OUT_OF_POLICY_NOTICE'
    | 'INSUFFICIENT_CREDITS'
    | 'STUDENT_INACTIVE';
  severity: Exclude<ConflictSeverity, 'ok'>;
  message: string;
}

export interface ConflictPreviewResult {
  severity: ConflictSeverity;
  items: ConflictItem[];
  requiresOverride: boolean;
  hasHardConflict: boolean;
}

export interface EvaluateMoveParams {
  lessonId?: string;
  student: Student | undefined;
  activeContracts: EnrollmentContract[];
  allLessons: Lesson[];
  originalStartUtc?: string;
  targetStartUtc: string;
  targetEndUtc: string;
  teacherTimeZone: string;
  workingHours?: TeacherWorkingHours;
  now?: Date;
  isNewLesson?: boolean;
}

export function intervalsOverlap(aStartMs: number, aEndMs: number, bStartMs: number, bEndMs: number): boolean {
  return aStartMs < bEndMs && bStartMs < aEndMs;
}

export function getStudentRemainingCredits(
  studentId: string,
  contracts: EnrollmentContract[],
): { hasTrackedContract: boolean; remaining: number } {
  const active = contracts.filter((c) => c.studentId === studentId && c.status === 'ACTIVE');
  const tracked = active.filter((c) => c.type !== 'MONTHLY_FIXED');
  if (tracked.length === 0) {
    return { hasTrackedContract: false, remaining: 0 };
  }
  return {
    hasTrackedContract: true,
    remaining: tracked.reduce((sum, c) => sum + c.remainingCredits, 0),
  };
}

export function evaluateSchedulingConflicts(params: EvaluateMoveParams): ConflictPreviewResult {
  const {
    lessonId,
    student,
    activeContracts,
    allLessons,
    originalStartUtc,
    targetStartUtc,
    targetEndUtc,
    teacherTimeZone,
    workingHours = DEFAULT_TEACHER_HOURS,
    now = new Date(),
    isNewLesson = false,
  } = params;

  const items: ConflictItem[] = [];
  const startMs = new Date(targetStartUtc).getTime();
  const endMs = new Date(targetEndUtc).getTime();

  // 1. Aluno inativo
  if (student && student.status !== 'ACTIVE') {
    items.push({
      code: 'STUDENT_INACTIVE',
      severity: 'error',
      message: `Aluno com status ${student.status}. Reative antes de agendar.`,
    });
  }

  // 2. Choque de horário com outra aula ativa (SCHEDULED)
  const conflicting = allLessons.find((other) => {
    if (other.id === lessonId) return false;
    if (other.status !== 'SCHEDULED') return false;
    return intervalsOverlap(
      startMs,
      endMs,
      new Date(other.scheduledStartUtc).getTime(),
      new Date(other.scheduledEndUtc).getTime(),
    );
  });

  if (conflicting) {
    items.push({
      code: 'TIME_SLOT_CONFLICT',
      severity: 'error',
      message: 'Conflito de horário com outra aula agendada neste intervalo.',
    });
  }

  // 3. Horário de trabalho do professor (no fuso do professor)
  const startParts = getZonedParts(targetStartUtc, teacherTimeZone);
  const endParts = getZonedParts(targetEndUtc, teacherTimeZone);
  const dow = dayOfWeekFromDateKey(startParts.dateKey);
  const endMinutes = endParts.hour * 60 + endParts.minute;
  const startMinutes = startParts.hour * 60 + startParts.minute;

  const outsideDay = !workingHours.workingDays.includes(dow);
  const outsideHours =
    startMinutes < workingHours.startHour * 60 ||
    endMinutes > workingHours.endHour * 60 ||
    startParts.dateKey !== endParts.dateKey;

  if (outsideDay || outsideHours) {
    items.push({
      code: 'OUTSIDE_WORKING_HOURS',
      severity: 'warning',
      message: `Fora do expediente padrão (${workingHours.startHour}:00–${workingHours.endHour}:00).`,
    });
  }

  // 4. Regra de antecedência para reagendamento
  if (!isNewLesson && originalStartUtc) {
    const hoursUntilOriginal = (new Date(originalStartUtc).getTime() - now.getTime()) / 3_600_000;
    if (hoursUntilOriginal < workingHours.cancellationNoticeHours) {
      items.push({
        code: 'OUT_OF_POLICY_NOTICE',
        severity: 'warning',
        message: `Reagendamento fora da antecedência de ${workingHours.cancellationNoticeHours}h (exige justificativa).`,
      });
    }
  }

  // 5. Falta de créditos
  if (student) {
    const creditInfo = getStudentRemainingCredits(student.id, activeContracts);
    if (isNewLesson && creditInfo.hasTrackedContract && creditInfo.remaining <= 0) {
      items.push({
        code: 'INSUFFICIENT_CREDITS',
        severity: 'error',
        message: 'Saldo insuficiente de créditos neste pacote.',
      });
    } else if (!isNewLesson && creditInfo.hasTrackedContract && creditInfo.remaining === 0) {
      items.push({
        code: 'INSUFFICIENT_CREDITS',
        severity: 'warning',
        message: 'Aluno sem créditos extras (reagendamento preserva o crédito já consumido).',
      });
    }
  }

  const hasHardConflict = items.some((i) => i.severity === 'error');
  const requiresOverride = items.some((i) => i.code === 'OUT_OF_POLICY_NOTICE');
  const severity: ConflictSeverity = hasHardConflict
    ? 'error'
    : items.length > 0
      ? 'warning'
      : 'ok';

  return { severity, items, requiresOverride, hasHardConflict };
}
