export type CefrLevel = 'A1' | 'A2' | 'B1' | 'B2' | 'C1' | 'C2';
export type LearningGoal = 'CONVERSATION' | 'BUSINESS' | 'EXAMS' | 'TRAVEL';
export type LessonChannel = 'MEET' | 'ZOOM' | 'IN_PERSON';
export type StudentStatus = 'ACTIVE' | 'PAUSED' | 'ENDED';

export type ContractType = 'MONTHLY_FIXED' | 'CREDIT_PACKAGE' | 'MAKEUP_CREDIT';
export type ContractStatus = 'ACTIVE' | 'EXHAUSTED' | 'EXPIRED' | 'CANCELLED';

export type LessonStatus =
  | 'SCHEDULED'
  | 'COMPLETED'
  | 'CANCELLED_ON_TIME'
  | 'CANCELLED_LATE'
  | 'NO_SHOW'
  | 'RESCHEDULED';
export type AttendanceStatus = 'PENDING' | 'PRESENT' | 'ABSENT' | 'MAKEUP';

export type MaterialType = 'LINK' | 'PDF' | 'AUDIO' | 'VOCABULARY';
export type HomeworkStatus = 'PENDING' | 'SUBMITTED' | 'REVIEWED';

export type LanguageSkill =
  | 'SPEAKING'
  | 'LISTENING'
  | 'READING'
  | 'WRITING'
  | 'GRAMMAR'
  | 'VOCABULARY';

export type InvoiceStatus = 'PENDING' | 'PAID' | 'OVERDUE' | 'WAIVED' | 'REFUNDED';

export interface Student {
  id: string;
  fullName: string;
  email: string;
  phone: string | null;
  cefrLevel: CefrLevel;
  learningGoal: LearningGoal;
  timezone: string;
  preferredChannel: LessonChannel;
  status: StudentStatus;
  createdAt: string;
  updatedAt: string;
}

export interface StudentNote {
  id: string;
  studentId: string;
  author: string;
  content: string;
  createdAt: string;
}

export interface EnrollmentContract {
  id: string;
  studentId: string;
  type: ContractType;
  totalCredits: number;
  remainingCredits: number;
  priceAmount: number;
  currency: string;
  billingDayOfMonth: number | null;
  validFrom: string;
  validUntil: string | null;
  status: ContractStatus;
  createdAt: string;
}

export interface Lesson {
  id: string;
  studentId: string;
  classGroupId: string | null;
  contractId: string | null;
  scheduledStartUtc: string;
  scheduledEndUtc: string;
  channel: LessonChannel;
  meetingUrl: string | null;
  status: LessonStatus;
  attendanceStatus: AttendanceStatus;
  postLessonSummary: string | null;
  recurrenceSeriesId: string | null;
  creditConsumed: boolean;
}

export interface Material {
  id: string;
  title: string;
  type: MaterialType;
  resourceUrl: string;
  cefrLevel: CefrLevel;
  tags: string[];
  description: string | null;
  createdAt: string;
}

export interface LessonAssignment {
  id: string;
  studentId: string;
  lessonSessionId: string | null;
  materialId: string | null;
  title: string;
  instructions: string;
  dueAt: string | null;
  status: HomeworkStatus;
  submissionNotes: string | null;
  teacherFeedback: string | null;
  submittedAt: string | null;
  reviewedAt: string | null;
}

export interface SkillAssessment {
  id: string;
  studentId: string;
  lessonSessionId: string | null;
  skill: LanguageSkill;
  score: number;
  targetCefrLevel: CefrLevel;
  rubricNotes: string;
  assessedAt: string;
}

export interface SkillProgressSummary {
  skill: LanguageSkill;
  assessmentCount: number;
  firstScore: number;
  latestScore: number;
  averageScore: number;
  delta: number;
}

export interface StudentProgressTimeline {
  studentId: string;
  currentCefrLevel: CefrLevel;
  skillSummaries: SkillProgressSummary[];
  entries: SkillAssessment[];
}

export interface Invoice {
  id: string;
  studentId: string;
  contractId: string | null;
  description: string;
  amount: number;
  currency: string;
  dueDate: string;
  status: InvoiceStatus;
  paymentProofUrl: string | null;
  notes: string | null;
  paidAt: string | null;
  idempotencyKey: string | null;
}

export interface MonthlyRevenueSummary {
  yearMonth: string;
  currency: string;
  totalBilled: number;
  totalPaid: number;
  totalPending: number;
  totalOverdue: number;
  totalWaived: number;
  totalRefunded: number;
  overdueCount: number;
  delinquencyRatePercent: number;
}

export interface StudentPortalView {
  student: Student;
  upcomingLessons: Lesson[];
  assignments: LessonAssignment[];
  materials: Material[];
  activeContracts: EnrollmentContract[];
  totalRemainingCredits: number;
  financialHistory: Invoice[];
}

export interface ApiErrorPayload {
  status: number;
  code: string;
  message: string;
  details?: Record<string, string>;
}

export class DomainApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly details: Record<string, string>;

  constructor(payload: ApiErrorPayload) {
    super(payload.message);
    this.name = 'DomainApiError';
    this.status = payload.status;
    this.code = payload.code;
    this.details = payload.details ?? {};
  }
}

export interface TeacherWorkingHours {
  startHour: number; // 0..23 in teacher timezone
  endHour: number;   // 1..24 in teacher timezone
  workingDays: number[]; // 0=Sun..6=Sat
  cancellationNoticeHours: number;
}

export const DEFAULT_TEACHER_HOURS: TeacherWorkingHours = {
  startHour: 8,
  endHour: 21,
  workingDays: [1, 2, 3, 4, 5, 6],
  cancellationNoticeHours: 24,
};

export interface CalendarFilters {
  studentId: string;
  cefrLevel: string;
  status: string;
  channel: string;
}

export type CalendarViewMode = 'day' | 'week' | 'month';
export type NavSection = 'calendar' | 'students' | 'curriculum' | 'billing' | 'portal';
