import type {
  AttendanceStatus,
  CefrLevel,
  ContractType,
  EnrollmentContract,
  Invoice,
  InvoiceStatus,
  LanguageSkill,
  LearningGoal,
  Lesson,
  LessonAssignment,
  LessonChannel,
  Material,
  MaterialType,
  MonthlyRevenueSummary,
  Student,
  StudentPortalView,
  StudentProgressTimeline,
  StudentStatus,
} from '@/domain/models';

export interface RegisterStudentInput {
  fullName: string;
  email: string;
  phone?: string;
  cefrLevel: CefrLevel;
  learningGoal: LearningGoal;
  timezone: string;
  preferredChannel: LessonChannel;
}

export interface CreateContractInput {
  type: ContractType;
  totalCredits?: number;
  priceAmount: number;
  currency?: string;
  billingDayOfMonth?: number;
  validUntil?: string;
}

export interface ScheduleLessonInput {
  studentId: string;
  contractId?: string;
  startUtc: string;
  durationMinutes: number;
  channel?: LessonChannel;
  meetingUrl?: string;
}

export interface RescheduleLessonInput {
  lessonId: string;
  newStartUtc: string;
  newDurationMinutes?: number;
  reason?: string;
  forceOutOfPolicyOverride?: boolean;
}

export interface CancelLessonInput {
  lessonId: string;
  reason?: string;
  forceOutOfPolicyOverride?: boolean;
}

export interface RecordAttendanceInput {
  lessonId: string;
  attendanceStatus: AttendanceStatus;
  postLessonSummary?: string;
}

export interface RegisterMaterialInput {
  title: string;
  type: MaterialType;
  resourceUrl: string;
  cefrLevel: CefrLevel;
  tags: string[];
  description?: string;
}

export interface AssignHomeworkInput {
  studentId: string;
  lessonSessionId?: string;
  materialId?: string;
  title: string;
  instructions: string;
  dueAt?: string;
}

export interface RecordAssessmentInput {
  studentId: string;
  lessonSessionId?: string;
  skill: LanguageSkill;
  score: number;
  targetCefrLevel?: CefrLevel;
  rubricNotes: string;
}

export interface GenerateInvoiceInput {
  contractId: string;
  referenceMonth: string;
  customDueDate?: string;
  customDescription?: string;
}

export interface ListInvoicesFilters {
  month?: string;
  status?: InvoiceStatus;
  studentId?: string;
}

export interface PayInvoiceInput {
  invoiceId: string;
  paymentProofUrl?: string;
  notes?: string;
  idempotencyKey?: string;
}

export type StorageCategory = 'MATERIALS' | 'PAYMENT_PROOFS' | 'ATTACHMENTS';

export interface UploadedAsset {
  objectKey: string;
  resourceUrl: string;
  contentType: string;
}

/**
 * DIP Port: Hooks e componentes consomem apenas esta abstração.
 */
export interface PlatformApiPort {
  readonly mode: 'http' | 'demo';

  // Students & Contracts
  listStudents(): Promise<Student[]>;
  registerStudent(input: RegisterStudentInput): Promise<Student>;
  updateStudentStatus(studentId: string, status: StudentStatus): Promise<Student>;
  listContracts(studentId: string): Promise<EnrollmentContract[]>;
  createContract(studentId: string, input: CreateContractInput): Promise<EnrollmentContract>;

  // Scheduling
  listLessons(fromUtc: string, toUtc: string): Promise<Lesson[]>;
  scheduleLesson(input: ScheduleLessonInput): Promise<Lesson>;
  rescheduleLesson(input: RescheduleLessonInput): Promise<Lesson>;
  cancelLesson(input: CancelLessonInput): Promise<Lesson>;
  recordAttendance(input: RecordAttendanceInput): Promise<Lesson>;

  // Curriculum & Assessments
  listMaterials(): Promise<Material[]>;
  registerMaterial(input: RegisterMaterialInput): Promise<Material>;
  assignHomework(input: AssignHomeworkInput): Promise<LessonAssignment>;
  submitHomework(assignmentId: string, notes: string): Promise<LessonAssignment>;
  reviewHomework(assignmentId: string, feedback: string): Promise<LessonAssignment>;
  recordAssessment(input: RecordAssessmentInput): Promise<void>;
  getProgressTimeline(studentId: string): Promise<StudentProgressTimeline>;

  // Billing
  listInvoices(filters?: ListInvoicesFilters): Promise<Invoice[]>;
  adjustCredits(contractId: string, delta: number, reason: string): Promise<EnrollmentContract>;
  getMonthlyRevenue(month: string, currency?: string): Promise<MonthlyRevenueSummary>;
  generateInvoice(input: GenerateInvoiceInput): Promise<Invoice>;
  payInvoice(input: PayInvoiceInput): Promise<Invoice>;
  waiveInvoice(invoiceId: string, reason: string): Promise<Invoice>;
  refundInvoice(invoiceId: string, reason: string): Promise<Invoice>;

  // Portal
  getStudentPortal(studentId: string): Promise<StudentPortalView>;

  // Storage (Amazon S3 Presigned Upload)
  uploadFile(category: StorageCategory, file: File): Promise<UploadedAsset>;
}
