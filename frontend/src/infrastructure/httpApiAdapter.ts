import { DomainApiError } from '@/domain/models';
import type {
  EnrollmentContract,
  Invoice,
  Lesson,
  LessonAssignment,
  Material,
  MonthlyRevenueSummary,
  Student,
  StudentPortalView,
  StudentProgressTimeline,
  StudentStatus,
} from '@/domain/models';
import type {
  AssignHomeworkInput,
  CancelLessonInput,
  CreateContractInput,
  GenerateInvoiceInput,
  ListInvoicesFilters,
  PayInvoiceInput,
  PlatformApiPort,
  RecordAssessmentInput,
  RecordAttendanceInput,
  RegisterMaterialInput,
  RegisterStudentInput,
  RescheduleLessonInput,
  ScheduleLessonInput,
  StorageCategory,
  UploadedAsset,
} from './apiPort';

interface PresignedUploadTicketDto {
  objectKey: string;
  uploadUrl: string;
  resourceUrl: string;
  contentType: string;
  expiresAt: string;
}

export function resolveConfiguredApiBaseUrl(): string {
  const configured = import.meta.env.VITE_API_BASE_URL?.trim();
  if (!configured) return '/api/v1';
  return configured.replace(/\/+$/, '');
}

interface RawApiError {
  code?: string;
  message?: string;
  details?: Record<string, string>;
}

/**
 * Adapter HTTP real para o backend Kotlin/Quarkus em /api/v1.
 */
export class HttpPlatformApiAdapter implements PlatformApiPort {
  readonly mode = 'http' as const;
  private readonly baseUrl: string;
  private readonly teacherTimeZone: string;

  constructor(baseUrl = resolveConfiguredApiBaseUrl(), teacherTimeZone = 'America/Sao_Paulo') {
    this.baseUrl = baseUrl;
    this.teacherTimeZone = teacherTimeZone;
  }

  private async request<T>(path: string, init?: RequestInit): Promise<T> {
    const response = await fetch(`${this.baseUrl}${path}`, {
      ...init,
      headers: {
        'Content-Type': 'application/json',
        'X-Timezone': this.teacherTimeZone,
        'X-Actor': 'teacher-web',
        ...init?.headers,
      },
    });

    if (!response.ok) {
      let body: RawApiError = {};
      try {
        body = (await response.json()) as RawApiError;
      } catch {
        // non-JSON fallback
      }
      throw new DomainApiError({
        status: response.status,
        code: body.code ?? `HTTP_${response.status}`,
        message: body.message ?? `Falha na requisição (${response.status})`,
        details: body.details,
      });
    }

    if (response.status === 204) return undefined as T;
    return (await response.json()) as T;
  }

  listStudents(): Promise<Student[]> {
    return this.request('/students');
  }

  registerStudent(input: RegisterStudentInput): Promise<Student> {
    return this.request('/students', { method: 'POST', body: JSON.stringify(input) });
  }

  updateStudentStatus(studentId: string, status: StudentStatus): Promise<Student> {
    return this.request(`/students/${studentId}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    });
  }

  listContracts(studentId: string): Promise<EnrollmentContract[]> {
    return this.request(`/students/${studentId}/contracts`);
  }

  createContract(studentId: string, input: CreateContractInput): Promise<EnrollmentContract> {
    return this.request(`/students/${studentId}/contracts`, {
      method: 'POST',
      body: JSON.stringify(input),
    });
  }

  listLessons(fromUtc: string, toUtc: string): Promise<Lesson[]> {
    const qs = new URLSearchParams({ from: fromUtc, to: toUtc });
    return this.request(`/lessons?${qs.toString()}`);
  }

  scheduleLesson(input: ScheduleLessonInput): Promise<Lesson> {
    return this.request('/lessons', { method: 'POST', body: JSON.stringify(input) });
  }

  rescheduleLesson(input: RescheduleLessonInput): Promise<Lesson> {
    return this.request(`/lessons/${input.lessonId}/reschedule`, {
      method: 'POST',
      body: JSON.stringify({
        newStartUtc: input.newStartUtc,
        newDurationMinutes: input.newDurationMinutes,
        reason: input.reason ?? '',
        forceOutOfPolicyOverride: input.forceOutOfPolicyOverride ?? false,
      }),
    });
  }

  cancelLesson(input: CancelLessonInput): Promise<Lesson> {
    return this.request(`/lessons/${input.lessonId}/cancel`, {
      method: 'POST',
      body: JSON.stringify({
        reason: input.reason ?? '',
        forceOutOfPolicyOverride: input.forceOutOfPolicyOverride ?? false,
      }),
    });
  }

  recordAttendance(input: RecordAttendanceInput): Promise<Lesson> {
    return this.request(`/lessons/${input.lessonId}/attendance`, {
      method: 'POST',
      body: JSON.stringify({
        attendanceStatus: input.attendanceStatus,
        postLessonSummary: input.postLessonSummary,
      }),
    });
  }

  listMaterials(): Promise<Material[]> {
    return this.request('/curriculum/materials');
  }

  registerMaterial(input: RegisterMaterialInput): Promise<Material> {
    return this.request('/curriculum/materials', {
      method: 'POST',
      body: JSON.stringify(input),
    });
  }

  assignHomework(input: AssignHomeworkInput): Promise<LessonAssignment> {
    return this.request('/curriculum/assignments', {
      method: 'POST',
      body: JSON.stringify(input),
    });
  }

  submitHomework(assignmentId: string, notes: string): Promise<LessonAssignment> {
    return this.request(`/curriculum/assignments/${assignmentId}/submit`, {
      method: 'POST',
      body: JSON.stringify({ submissionNotes: notes }),
    });
  }

  reviewHomework(assignmentId: string, feedback: string): Promise<LessonAssignment> {
    return this.request(`/curriculum/assignments/${assignmentId}/review`, {
      method: 'POST',
      body: JSON.stringify({ teacherFeedback: feedback }),
    });
  }

  async recordAssessment(input: RecordAssessmentInput): Promise<void> {
    await this.request('/assessments', { method: 'POST', body: JSON.stringify(input) });
  }

  getProgressTimeline(studentId: string): Promise<StudentProgressTimeline> {
    return this.request(`/assessments/students/${studentId}/timeline`);
  }

  listInvoices(filters?: ListInvoicesFilters): Promise<Invoice[]> {
    const qs = new URLSearchParams();
    if (filters?.month) qs.set('month', filters.month);
    if (filters?.status) qs.set('status', filters.status);
    if (filters?.studentId) qs.set('studentId', filters.studentId);
    const query = qs.toString();
    return this.request(`/billing/invoices${query ? `?${query}` : ''}`);
  }

  adjustCredits(contractId: string, delta: number, reason: string): Promise<EnrollmentContract> {
    return this.request(`/billing/contracts/${contractId}/credits/adjust`, {
      method: 'POST',
      body: JSON.stringify({ delta, reason }),
    });
  }

  getMonthlyRevenue(month: string, currency = 'BRL'): Promise<MonthlyRevenueSummary> {
    const qs = new URLSearchParams({ month, currency });
    return this.request(`/billing/reports/monthly?${qs.toString()}`);
  }

  generateInvoice(input: GenerateInvoiceInput): Promise<Invoice> {
    return this.request('/billing/invoices', { method: 'POST', body: JSON.stringify(input) });
  }

  payInvoice(input: PayInvoiceInput): Promise<Invoice> {
    return this.request(`/billing/invoices/${input.invoiceId}/pay`, {
      method: 'POST',
      body: JSON.stringify({
        paymentProofUrl: input.paymentProofUrl,
        notes: input.notes,
      }),
      headers: {
        'Idempotency-Key': input.idempotencyKey ?? crypto.randomUUID(),
      },
    });
  }

  waiveInvoice(invoiceId: string, reason: string): Promise<Invoice> {
    return this.request(`/billing/invoices/${invoiceId}/waive`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    });
  }

  refundInvoice(invoiceId: string, reason: string): Promise<Invoice> {
    return this.request(`/billing/invoices/${invoiceId}/refund`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    });
  }

  getStudentPortal(studentId: string): Promise<StudentPortalView> {
    return this.request(`/portal/students/${studentId}`);
  }

  async uploadFile(category: StorageCategory, file: File): Promise<UploadedAsset> {
    const contentType = file.type || 'application/octet-stream';
    const ticket = await this.request<PresignedUploadTicketDto>('/storage/presigned-upload', {
      method: 'POST',
      body: JSON.stringify({
        category,
        fileName: file.name,
        contentType,
        fileSizeBytes: file.size,
      }),
    });

    const uploadResponse = await fetch(ticket.uploadUrl, {
      method: 'PUT',
      headers: {
        'Content-Type': ticket.contentType,
      },
      body: file,
    });

    if (!uploadResponse.ok) {
      throw new DomainApiError({
        status: uploadResponse.status,
        code: 'S3_UPLOAD_FAILED',
        message: `Falha ao enviar arquivo ao Amazon S3 (${uploadResponse.status}).`,
      });
    }

    return {
      objectKey: ticket.objectKey,
      resourceUrl: ticket.resourceUrl,
      contentType: ticket.contentType,
    };
  }
}
