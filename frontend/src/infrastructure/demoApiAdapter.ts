import { DomainApiError } from '@/domain/models';
import type {
  EnrollmentContract,
  Invoice,
  Lesson,
  LessonAssignment,
  Material,
  MonthlyRevenueSummary,
  SkillAssessment,
  SkillProgressSummary,
  Student,
  StudentPortalView,
  StudentProgressTimeline,
  StudentStatus,
} from '@/domain/models';
import {
  addDaysToDateKey,
  currentYearMonth,
  getZonedParts,
  startOfWeekDateKey,
  zonedLocalToUtcIso,
} from '@/domain/timezone';
import { intervalsOverlap } from '@/domain/conflictEngine';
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

const delay = (ms: number) => new Promise((resolve) => setTimeout(resolve, ms));
const uid = () => crypto.randomUUID();

/**
 * Adapter em memória para uso imediato no navegador mesmo sem Docker/PostgreSQL local.
 * Aplica as mesmas invariantes de domínio do backend Kotlin/Quarkus (conflitos 409, créditos 422, antecedência).
 */
export class InMemoryDemoApiAdapter implements PlatformApiPort {
  readonly mode = 'demo' as const;
  private readonly teacherTz = 'America/Sao_Paulo';
  private students: Student[] = [];
  private contracts: EnrollmentContract[] = [];
  private lessons: Lesson[] = [];
  private materials: Material[] = [];
  private assignments: LessonAssignment[] = [];
  private assessments: SkillAssessment[] = [];
  private invoices: Invoice[] = [];

  constructor() {
    this.seed();
  }

  private seed() {
    const nowIso = new Date().toISOString();
    const todayKey = getZonedParts(new Date(), this.teacherTz).dateKey;
    const weekStart = startOfWeekDateKey(todayKey);
    const month = currentYearMonth(this.teacherTz);

    const s1: Student = {
      id: 'st-ana-b2',
      fullName: 'Ana Clara Ribeiro',
      email: 'ana.ribeiro@exemplo.com',
      phone: '+55 11 99123-4567',
      cefrLevel: 'B2',
      learningGoal: 'BUSINESS',
      timezone: 'America/Sao_Paulo',
      preferredChannel: 'MEET',
      status: 'ACTIVE',
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    const s2: Student = {
      id: 'st-rafael-b1',
      fullName: 'Rafael Mendes',
      email: 'rafael.mendes@exemplo.com',
      phone: '+55 11 98234-9988',
      cefrLevel: 'B1',
      learningGoal: 'CONVERSATION',
      timezone: 'America/Sao_Paulo',
      preferredChannel: 'ZOOM',
      status: 'ACTIVE',
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    const s3: Student = {
      id: 'st-beatriz-c1',
      fullName: 'Beatriz Duarte',
      email: 'beatriz.duarte@exemplo.com',
      phone: '+44 7700 900123',
      cefrLevel: 'C1',
      learningGoal: 'EXAMS',
      timezone: 'Europe/London',
      preferredChannel: 'MEET',
      status: 'ACTIVE',
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    const s4: Student = {
      id: 'st-pedro-a2',
      fullName: 'Pedro Henrique Costa',
      email: 'pedro.costa@exemplo.com',
      phone: '+55 11 97111-2233',
      cefrLevel: 'A2',
      learningGoal: 'TRAVEL',
      timezone: 'America/Sao_Paulo',
      preferredChannel: 'IN_PERSON',
      status: 'ACTIVE',
      createdAt: nowIso,
      updatedAt: nowIso,
    };
    const s5: Student = {
      id: 'st-camila-a1',
      fullName: 'Camila Nogueira',
      email: 'camila.nogueira@exemplo.com',
      phone: '+55 11 96655-4411',
      cefrLevel: 'A1',
      learningGoal: 'TRAVEL',
      timezone: 'America/Sao_Paulo',
      preferredChannel: 'ZOOM',
      status: 'PAUSED',
      createdAt: nowIso,
      updatedAt: nowIso,
    };

    this.students = [s1, s2, s3, s4, s5];

    this.contracts = [
      {
        id: 'ct-ana',
        studentId: s1.id,
        type: 'CREDIT_PACKAGE',
        totalCredits: 8,
        remainingCredits: 5,
        priceAmount: 960,
        currency: 'BRL',
        billingDayOfMonth: null,
        validFrom: nowIso,
        validUntil: null,
        status: 'ACTIVE',
        createdAt: nowIso,
      },
      {
        id: 'ct-rafael',
        studentId: s2.id,
        type: 'MONTHLY_FIXED',
        totalCredits: 0,
        remainingCredits: 0,
        priceAmount: 680,
        currency: 'BRL',
        billingDayOfMonth: 10,
        validFrom: nowIso,
        validUntil: null,
        status: 'ACTIVE',
        createdAt: nowIso,
      },
      {
        id: 'ct-beatriz',
        studentId: s3.id,
        type: 'CREDIT_PACKAGE',
        totalCredits: 6,
        remainingCredits: 1,
        priceAmount: 900,
        currency: 'BRL',
        billingDayOfMonth: null,
        validFrom: nowIso,
        validUntil: null,
        status: 'ACTIVE',
        createdAt: nowIso,
      },
      {
        id: 'ct-pedro',
        studentId: s4.id,
        type: 'CREDIT_PACKAGE',
        totalCredits: 4,
        remainingCredits: 0,
        priceAmount: 480,
        currency: 'BRL',
        billingDayOfMonth: null,
        validFrom: nowIso,
        validUntil: null,
        status: 'EXHAUSTED',
        createdAt: nowIso,
      },
    ];

    const slot = (dayOffset: number, hour: number, durationMin = 60) => {
      const dk = addDaysToDateKey(weekStart, dayOffset);
      const scheduledStartUtc = zonedLocalToUtcIso(dk, hour, 0, this.teacherTz);
      const scheduledEndUtc = new Date(new Date(scheduledStartUtc).getTime() + durationMin * 60_000).toISOString();
      return { scheduledStartUtc, scheduledEndUtc };
    };

    this.lessons = [
      {
        id: 'ls-1',
        studentId: s1.id,
        classGroupId: null,
        contractId: 'ct-ana',
        ...slot(0, 9, 60),
        channel: 'MEET',
        meetingUrl: 'https://meet.google.com/my-english-studio-ana',
        status: 'COMPLETED',
        attendanceStatus: 'PRESENT',
        postLessonSummary: 'Simulação de apresentação executiva e uso de hedging expressions.',
        recurrenceSeriesId: 'ser-ana',
        creditConsumed: true,
      },
      {
        id: 'ls-2',
        studentId: s2.id,
        classGroupId: null,
        contractId: 'ct-rafael',
        ...slot(1, 10, 60),
        channel: 'ZOOM',
        meetingUrl: 'https://zoom.us/j/99887766',
        status: 'SCHEDULED',
        attendanceStatus: 'PENDING',
        postLessonSummary: null,
        recurrenceSeriesId: 'ser-rafael',
        creditConsumed: false,
      },
      {
        id: 'ls-3',
        studentId: s3.id,
        classGroupId: null,
        contractId: 'ct-beatriz',
        ...slot(2, 14, 90),
        channel: 'MEET',
        meetingUrl: 'https://meet.google.com/my-english-studio-bea',
        status: 'SCHEDULED',
        attendanceStatus: 'PENDING',
        postLessonSummary: null,
        recurrenceSeriesId: null,
        creditConsumed: true,
      },
      {
        id: 'ls-4',
        studentId: s4.id,
        classGroupId: null,
        contractId: 'ct-pedro',
        ...slot(3, 18, 60),
        channel: 'IN_PERSON',
        meetingUrl: null,
        status: 'SCHEDULED',
        attendanceStatus: 'PENDING',
        postLessonSummary: null,
        recurrenceSeriesId: null,
        creditConsumed: true,
      },
      {
        id: 'ls-5',
        studentId: s1.id,
        classGroupId: null,
        contractId: 'ct-ana',
        ...slot(4, 9, 60),
        channel: 'MEET',
        meetingUrl: 'https://meet.google.com/my-english-studio-ana',
        status: 'SCHEDULED',
        attendanceStatus: 'PENDING',
        postLessonSummary: null,
        recurrenceSeriesId: 'ser-ana',
        creditConsumed: true,
      },
      {
        id: 'ls-6',
        studentId: s2.id,
        classGroupId: null,
        contractId: 'ct-rafael',
        ...slot(4, 15, 60),
        channel: 'ZOOM',
        meetingUrl: 'https://zoom.us/j/99887766',
        status: 'SCHEDULED',
        attendanceStatus: 'PENDING',
        postLessonSummary: null,
        recurrenceSeriesId: 'ser-rafael',
        creditConsumed: false,
      },
    ];

    this.materials = [
      {
        id: 'mat-1',
        title: 'Executive Negotiations — Phrasal Verbs',
        type: 'PDF',
        resourceUrl: 'https://materials.my-english-studio.local/negotiations-b2.pdf',
        cefrLevel: 'B2',
        tags: ['business', 'speaking'],
        description: 'Guia prático de negociação e expressões diplomáticas.',
        createdAt: nowIso,
      },
      {
        id: 'mat-2',
        title: 'IELTS Writing Task 2 — Cohesion Bank',
        type: 'VOCABULARY',
        resourceUrl: 'https://materials.my-english-studio.local/ielts-cohesion-c1.pdf',
        cefrLevel: 'C1',
        tags: ['exams', 'writing'],
        description: 'Conectivos avançados e estruturas de argumentação.',
        createdAt: nowIso,
      },
      {
        id: 'mat-3',
        title: 'Travel Check-in & Airport Listening',
        type: 'AUDIO',
        resourceUrl: 'https://materials.my-english-studio.local/airport-a2.mp3',
        cefrLevel: 'A2',
        tags: ['travel', 'listening'],
        description: 'Áudio curto com diálogos reais de imigração e embarque.',
        createdAt: nowIso,
      },
    ];

    this.assignments = [
      {
        id: 'hw-1',
        studentId: s1.id,
        lessonSessionId: 'ls-1',
        materialId: 'mat-1',
        title: 'Follow-up email após reunião de orçamento',
        instructions: 'Escreva um e-mail curto usando 4 phrasal verbs do PDF.',
        dueAt: addDaysToDateKey(todayKey, 3) + 'T23:59:00Z',
        status: 'SUBMITTED',
        submissionNotes: 'Enviado com foco em tom diplomático.',
        teacherFeedback: null,
        submittedAt: nowIso,
        reviewedAt: null,
      },
      {
        id: 'hw-2',
        studentId: s3.id,
        lessonSessionId: 'ls-3',
        materialId: 'mat-2',
        title: 'Redação IELTS Task 2 (250 palavras)',
        instructions: 'Tema: impacto do trabalho remoto na cultura corporativa.',
        dueAt: addDaysToDateKey(todayKey, 5) + 'T23:59:00Z',
        status: 'PENDING',
        submissionNotes: null,
        teacherFeedback: null,
        submittedAt: null,
        reviewedAt: null,
      },
    ];

    const pastIso = (daysAgo: number) => new Date(Date.now() - daysAgo * 86_400_000).toISOString();
    this.assessments = [
      { id: 'as-1', studentId: s1.id, lessonSessionId: null, skill: 'SPEAKING', score: 6.8, targetCefrLevel: 'B2', rubricNotes: 'Boa fluência, ajustar entonação.', assessedAt: pastIso(45) },
      { id: 'as-2', studentId: s1.id, lessonSessionId: 'ls-1', skill: 'SPEAKING', score: 8.2, targetCefrLevel: 'B2', rubricNotes: 'Excelente confiança em roleplay.', assessedAt: pastIso(7) },
      { id: 'as-3', studentId: s1.id, lessonSessionId: null, skill: 'LISTENING', score: 8.0, targetCefrLevel: 'B2', rubricNotes: 'Compreendeu áudio nativo sem legenda.', assessedAt: pastIso(14) },
      { id: 'as-4', studentId: s3.id, lessonSessionId: null, skill: 'WRITING', score: 8.6, targetCefrLevel: 'C1', rubricNotes: 'Coesão exemplar; revisar preposições.', assessedAt: pastIso(10) },
    ];

    this.invoices = [
      {
        id: 'inv-1',
        studentId: s1.id,
        contractId: 'ct-ana',
        description: 'Pacote 8 aulas — B2 Business',
        amount: 960,
        currency: 'BRL',
        dueDate: `${month}-05`,
        status: 'PAID',
        paymentProofUrl: 'https://pix.exemplo.com/comp-001',
        notes: 'Pago via PIX',
        paidAt: nowIso,
        idempotencyKey: 'demo-pay-1',
      },
      {
        id: 'inv-2',
        studentId: s2.id,
        contractId: 'ct-rafael',
        description: `Mensalidade — ${month}`,
        amount: 680,
        currency: 'BRL',
        dueDate: `${month}-10`,
        status: 'PENDING',
        paymentProofUrl: null,
        notes: null,
        paidAt: null,
        idempotencyKey: null,
      },
      {
        id: 'inv-3',
        studentId: s4.id,
        contractId: 'ct-pedro',
        description: 'Pacote 4 aulas — A2 Travel',
        amount: 480,
        currency: 'BRL',
        dueDate: `${month}-02`,
        status: 'OVERDUE',
        paymentProofUrl: null,
        notes: 'Aguardando retorno do aluno',
        paidAt: null,
        idempotencyKey: null,
      },
    ];
  }

  async listStudents(): Promise<Student[]> {
    await delay(140);
    return [...this.students];
  }

  async registerStudent(input: RegisterStudentInput): Promise<Student> {
    await delay(200);
    const email = input.email.trim().toLowerCase();
    if (this.students.some((s) => s.email === email)) {
      throw new DomainApiError({
        status: 409,
        code: 'EMAIL_ALREADY_EXISTS',
        message: `Já existe um aluno cadastrado com o e-mail ${email}.`,
      });
    }
    const now = new Date().toISOString();
    const student: Student = {
      id: uid(),
      fullName: input.fullName.trim(),
      email,
      phone: input.phone?.trim() || null,
      cefrLevel: input.cefrLevel,
      learningGoal: input.learningGoal,
      timezone: input.timezone,
      preferredChannel: input.preferredChannel,
      status: 'ACTIVE',
      createdAt: now,
      updatedAt: now,
    };
    this.students.unshift(student);
    return student;
  }

  async updateStudentStatus(studentId: string, status: StudentStatus): Promise<Student> {
    await delay(160);
    const student = this.students.find((s) => s.id === studentId);
    if (!student) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Aluno não encontrado.' });
    if (student.status === 'ENDED' && status !== 'ENDED') {
      throw new DomainApiError({
        status: 409,
        code: 'INVALID_STATE_TRANSITION',
        message: 'Não é possível reativar um aluno com matrícula encerrada.',
      });
    }
    student.status = status;
    student.updatedAt = new Date().toISOString();
    return { ...student };
  }

  async listContracts(studentId: string): Promise<EnrollmentContract[]> {
    await delay(100);
    return this.contracts.filter((c) => c.studentId === studentId).map((c) => ({ ...c }));
  }

  async createContract(studentId: string, input: CreateContractInput): Promise<EnrollmentContract> {
    await delay(180);
    const now = new Date().toISOString();
    const contract: EnrollmentContract = {
      id: uid(),
      studentId,
      type: input.type,
      totalCredits: input.type === 'MONTHLY_FIXED' ? 0 : (input.totalCredits ?? 4),
      remainingCredits: input.type === 'MONTHLY_FIXED' ? 0 : (input.totalCredits ?? 4),
      priceAmount: input.priceAmount,
      currency: input.currency ?? 'BRL',
      billingDayOfMonth: input.type === 'MONTHLY_FIXED' ? (input.billingDayOfMonth ?? 10) : null,
      validFrom: now,
      validUntil: input.validUntil ?? null,
      status: 'ACTIVE',
      createdAt: now,
    };
    this.contracts.unshift(contract);
    return { ...contract };
  }

  async listLessons(_fromUtc: string, _toUtc: string): Promise<Lesson[]> {
    await delay(160);
    return this.lessons.map((l) => ({ ...l }));
  }

  async scheduleLesson(input: ScheduleLessonInput): Promise<Lesson> {
    await delay(240);
    const student = this.students.find((s) => s.id === input.studentId);
    if (!student) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Aluno não encontrado.' });
    if (student.status !== 'ACTIVE') {
      throw new DomainApiError({
        status: 422,
        code: 'STUDENT_BLOCKED',
        message: 'Apenas alunos ativos podem agendar novas aulas.',
      });
    }

    const startMs = new Date(input.startUtc).getTime();
    const endMs = startMs + input.durationMinutes * 60_000;
    const conflict = this.lessons.find(
      (l) =>
        l.status === 'SCHEDULED' &&
        intervalsOverlap(startMs, endMs, new Date(l.scheduledStartUtc).getTime(), new Date(l.scheduledEndUtc).getTime()),
    );
    if (conflict) {
      throw new DomainApiError({
        status: 409,
        code: 'TIME_SLOT_CONFLICT',
        message: 'Conflito de horário: já existe outra aula agendada neste intervalo.',
      });
    }

    const activeContract = input.contractId
      ? this.contracts.find((c) => c.id === input.contractId)
      : this.contracts.find((c) => c.studentId === student.id && c.status === 'ACTIVE');

    if (activeContract && activeContract.type !== 'MONTHLY_FIXED') {
      if (activeContract.remainingCredits < 1) {
        throw new DomainApiError({
          status: 422,
          code: 'INSUFFICIENT_CREDITS',
          message: 'Saldo insuficiente de créditos no pacote do aluno.',
        });
      }
      activeContract.remainingCredits -= 1;
      if (activeContract.remainingCredits === 0) activeContract.status = 'EXHAUSTED';
    }

    const lesson: Lesson = {
      id: uid(),
      studentId: student.id,
      classGroupId: null,
      contractId: activeContract?.id ?? null,
      scheduledStartUtc: new Date(startMs).toISOString(),
      scheduledEndUtc: new Date(endMs).toISOString(),
      channel: input.channel ?? student.preferredChannel,
      meetingUrl: input.meetingUrl ?? null,
      status: 'SCHEDULED',
      attendanceStatus: 'PENDING',
      postLessonSummary: null,
      recurrenceSeriesId: null,
      creditConsumed: activeContract ? activeContract.type !== 'MONTHLY_FIXED' : false,
    };
    this.lessons.push(lesson);
    return { ...lesson };
  }

  async rescheduleLesson(input: RescheduleLessonInput): Promise<Lesson> {
    await delay(320);
    const original = this.lessons.find((l) => l.id === input.lessonId);
    if (!original) {
      throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Aula não encontrada.' });
    }
    if (original.status !== 'SCHEDULED') {
      throw new DomainApiError({
        status: 409,
        code: 'INVALID_STATE_TRANSITION',
        message: 'Apenas aulas agendadas podem ser reagendadas.',
      });
    }

    const duration =
      input.newDurationMinutes ??
      Math.round((new Date(original.scheduledEndUtc).getTime() - new Date(original.scheduledStartUtc).getTime()) / 60_000);
    const startMs = new Date(input.newStartUtc).getTime();
    const endMs = startMs + duration * 60_000;

    const conflict = this.lessons.find(
      (l) =>
        l.id !== original.id &&
        l.status === 'SCHEDULED' &&
        intervalsOverlap(startMs, endMs, new Date(l.scheduledStartUtc).getTime(), new Date(l.scheduledEndUtc).getTime()),
    );
    if (conflict) {
      throw new DomainApiError({
        status: 409,
        code: 'TIME_SLOT_CONFLICT',
        message: 'O servidor detectou conflito de horário neste slot. Alteração desfeita.',
      });
    }

    const hoursAhead = (new Date(original.scheduledStartUtc).getTime() - Date.now()) / 3_600_000;
    if (hoursAhead < 24 && !input.forceOutOfPolicyOverride) {
      throw new DomainApiError({
        status: 422,
        code: 'OUT_OF_POLICY_RESCHEDULE',
        message: 'Reagendamento viola a antecedência mínima de 24h. Use o override com justificativa.',
      });
    }

    original.status = 'RESCHEDULED';
    const replacement: Lesson = {
      ...original,
      id: uid(),
      scheduledStartUtc: new Date(startMs).toISOString(),
      scheduledEndUtc: new Date(endMs).toISOString(),
      status: 'SCHEDULED',
      attendanceStatus: 'PENDING',
    };
    this.lessons.push(replacement);
    return { ...replacement };
  }

  async cancelLesson(input: CancelLessonInput): Promise<Lesson> {
    await delay(200);
    const lesson = this.lessons.find((l) => l.id === input.lessonId);
    if (!lesson) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Aula não encontrada.' });
    if (lesson.status !== 'SCHEDULED') {
      throw new DomainApiError({
        status: 409,
        code: 'INVALID_STATE_TRANSITION',
        message: 'Apenas aulas agendadas podem ser canceladas.',
      });
    }
    const hoursAhead = (new Date(lesson.scheduledStartUtc).getTime() - Date.now()) / 3_600_000;
    const onTime = hoursAhead >= 24 || input.forceOutOfPolicyOverride;
    lesson.status = onTime ? 'CANCELLED_ON_TIME' : 'CANCELLED_LATE';
    if (onTime && lesson.creditConsumed && lesson.contractId) {
      const ct = this.contracts.find((c) => c.id === lesson.contractId);
      if (ct && ct.type !== 'MONTHLY_FIXED') {
        ct.remainingCredits += 1;
        ct.status = 'ACTIVE';
      }
    }
    return { ...lesson };
  }

  async recordAttendance(input: RecordAttendanceInput): Promise<Lesson> {
    await delay(180);
    const lesson = this.lessons.find((l) => l.id === input.lessonId);
    if (!lesson) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Aula não encontrada.' });
    if (lesson.status !== 'SCHEDULED') {
      throw new DomainApiError({
        status: 409,
        code: 'INVALID_STATE_TRANSITION',
        message: 'Apenas aulas agendadas podem receber registro de presença.',
      });
    }
    lesson.attendanceStatus = input.attendanceStatus;
    lesson.status = input.attendanceStatus === 'ABSENT' ? 'NO_SHOW' : 'COMPLETED';
    lesson.postLessonSummary = input.postLessonSummary ?? lesson.postLessonSummary;
    return { ...lesson };
  }

  async listMaterials(): Promise<Material[]> {
    await delay(120);
    return [...this.materials];
  }

  async registerMaterial(input: RegisterMaterialInput): Promise<Material> {
    await delay(160);
    const mat: Material = { id: uid(), ...input, description: input.description ?? null, createdAt: new Date().toISOString() };
    this.materials.unshift(mat);
    return mat;
  }

  async assignHomework(input: AssignHomeworkInput): Promise<LessonAssignment> {
    await delay(160);
    const hw: LessonAssignment = {
      id: uid(),
      studentId: input.studentId,
      lessonSessionId: input.lessonSessionId ?? null,
      materialId: input.materialId ?? null,
      title: input.title,
      instructions: input.instructions,
      dueAt: input.dueAt ?? null,
      status: 'PENDING',
      submissionNotes: null,
      teacherFeedback: null,
      submittedAt: null,
      reviewedAt: null,
    };
    this.assignments.unshift(hw);
    return hw;
  }

  async submitHomework(assignmentId: string, notes: string): Promise<LessonAssignment> {
    await delay(140);
    const hw = this.assignments.find((a) => a.id === assignmentId);
    if (!hw) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Tarefa não encontrada.' });
    hw.status = 'SUBMITTED';
    hw.submissionNotes = notes;
    hw.submittedAt = new Date().toISOString();
    return { ...hw };
  }

  async reviewHomework(assignmentId: string, feedback: string): Promise<LessonAssignment> {
    await delay(140);
    const hw = this.assignments.find((a) => a.id === assignmentId);
    if (!hw) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Tarefa não encontrada.' });
    hw.status = 'REVIEWED';
    hw.teacherFeedback = feedback;
    hw.reviewedAt = new Date().toISOString();
    return { ...hw };
  }

  async recordAssessment(input: RecordAssessmentInput): Promise<void> {
    await delay(160);
    const student = this.students.find((s) => s.id === input.studentId);
    if (!student) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Aluno não encontrado.' });
    this.assessments.push({
      id: uid(),
      studentId: input.studentId,
      lessonSessionId: input.lessonSessionId ?? null,
      skill: input.skill,
      score: input.score,
      targetCefrLevel: input.targetCefrLevel ?? student.cefrLevel,
      rubricNotes: input.rubricNotes,
      assessedAt: new Date().toISOString(),
    });
  }

  async getProgressTimeline(studentId: string): Promise<StudentProgressTimeline> {
    await delay(120);
    const student = this.students.find((s) => s.id === studentId);
    if (!student) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Aluno não encontrado.' });
    const entries = this.assessments
      .filter((a) => a.studentId === studentId)
      .sort((a, b) => a.assessedAt.localeCompare(b.assessedAt));
    const bySkill = new Map<SkillAssessment['skill'], SkillAssessment[]>();
    for (const e of entries) {
      const list = bySkill.get(e.skill) ?? [];
      list.push(e);
      bySkill.set(e.skill, list);
    }
    const skillSummaries: SkillProgressSummary[] = Array.from(bySkill.entries()).map(([skill, list]) => {
      const first = list[0]?.score ?? 0;
      const latest = list[list.length - 1]?.score ?? 0;
      const avg = Number((list.reduce((s, x) => s + x.score, 0) / list.length).toFixed(2));
      return {
        skill,
        assessmentCount: list.length,
        firstScore: first,
        latestScore: latest,
        averageScore: avg,
        delta: Number((latest - first).toFixed(1)),
      };
    });
    return { studentId, currentCefrLevel: student.cefrLevel, skillSummaries, entries };
  }

  async listInvoices(filters?: ListInvoicesFilters): Promise<Invoice[]> {
    await delay(120);
    return this.invoices
      .filter((i) => {
        if (filters?.month && !i.dueDate.startsWith(filters.month)) return false;
        if (filters?.status && i.status !== filters.status) return false;
        if (filters?.studentId && i.studentId !== filters.studentId) return false;
        return true;
      })
      .map((i) => ({ ...i }));
  }

  async adjustCredits(contractId: string, delta: number, _reason: string): Promise<EnrollmentContract> {
    await delay(150);
    const ct = this.contracts.find((c) => c.id === contractId);
    if (!ct) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Contrato não encontrado.' });
    if (ct.type === 'MONTHLY_FIXED') {
      throw new DomainApiError({
        status: 422,
        code: 'INVALID_CONTRACT_TYPE',
        message: 'Apenas pacotes de créditos ou reposição permitem ajuste de saldo.',
      });
    }
    const nextBalance = ct.remainingCredits + delta;
    if (nextBalance < 0) {
      throw new DomainApiError({
        status: 422,
        code: 'INSUFFICIENT_CREDITS',
        message: 'O ajuste deixaria o saldo de créditos negativo.',
      });
    }
    ct.remainingCredits = nextBalance;
    if (delta > 0) ct.totalCredits += delta;
    ct.status = nextBalance === 0 ? 'EXHAUSTED' : 'ACTIVE';
    return { ...ct };
  }

  async getMonthlyRevenue(month: string, currency = 'BRL'): Promise<MonthlyRevenueSummary> {
    await delay(120);
    const list = this.invoices.filter((i) => i.currency === currency && i.dueDate.startsWith(month));
    const sum = (st: Invoice['status']) => list.filter((i) => i.status === st).reduce((s, x) => s + x.amount, 0);
    const totalPaid = sum('PAID');
    const totalPending = sum('PENDING');
    const totalOverdue = sum('OVERDUE');
    const totalWaived = sum('WAIVED');
    const totalRefunded = sum('REFUNDED');
    const totalBilled = totalPaid + totalPending + totalOverdue;
    const overdueCount = list.filter((i) => i.status === 'OVERDUE').length;
    return {
      yearMonth: month,
      currency,
      totalBilled,
      totalPaid,
      totalPending,
      totalOverdue,
      totalWaived,
      totalRefunded,
      overdueCount,
      delinquencyRatePercent: totalBilled === 0 ? 0 : Number(((totalOverdue / totalBilled) * 100).toFixed(2)),
    };
  }

  async generateInvoice(input: GenerateInvoiceInput): Promise<Invoice> {
    await delay(180);
    const ct = this.contracts.find((c) => c.id === input.contractId);
    if (!ct) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Contrato não encontrado.' });
    const inv: Invoice = {
      id: uid(),
      studentId: ct.studentId,
      contractId: ct.id,
      description: input.customDescription || `Cobrança ${input.referenceMonth}`,
      amount: ct.priceAmount,
      currency: ct.currency,
      dueDate: input.customDueDate || `${input.referenceMonth}-10`,
      status: 'PENDING',
      paymentProofUrl: null,
      notes: null,
      paidAt: null,
      idempotencyKey: null,
    };
    this.invoices.unshift(inv);
    return { ...inv };
  }

  async payInvoice(input: PayInvoiceInput): Promise<Invoice> {
    await delay(180);
    const inv = this.invoices.find((i) => i.id === input.invoiceId);
    if (!inv) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Fatura não encontrada.' });
    inv.status = 'PAID';
    inv.paymentProofUrl = input.paymentProofUrl ?? inv.paymentProofUrl;
    inv.notes = input.notes ?? 'Baixa manual';
    inv.paidAt = new Date().toISOString();
    return { ...inv };
  }

  async waiveInvoice(invoiceId: string, reason: string): Promise<Invoice> {
    await delay(160);
    const inv = this.invoices.find((i) => i.id === invoiceId);
    if (!inv) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Fatura não encontrada.' });
    if (inv.status !== 'PENDING' && inv.status !== 'OVERDUE') {
      throw new DomainApiError({
        status: 409,
        code: 'INVALID_STATE_TRANSITION',
        message: 'Apenas faturas pendentes ou vencidas podem ser isentadas.',
      });
    }
    inv.status = 'WAIVED';
    inv.notes = reason;
    return { ...inv };
  }

  async refundInvoice(invoiceId: string, reason: string): Promise<Invoice> {
    await delay(160);
    const inv = this.invoices.find((i) => i.id === invoiceId);
    if (!inv) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Fatura não encontrada.' });
    if (inv.status !== 'PAID') {
      throw new DomainApiError({
        status: 409,
        code: 'INVALID_STATE_TRANSITION',
        message: 'Apenas faturas pagas podem ser estornadas.',
      });
    }
    inv.status = 'REFUNDED';
    inv.notes = reason;
    return { ...inv };
  }

  async getStudentPortal(studentId: string): Promise<StudentPortalView> {
    await delay(130);
    const student = this.students.find((s) => s.id === studentId);
    if (!student) throw new DomainApiError({ status: 404, code: 'NOT_FOUND', message: 'Aluno não encontrado.' });
    const activeContracts = this.contracts.filter((c) => c.studentId === studentId && c.status === 'ACTIVE');
    return {
      student,
      upcomingLessons: this.lessons
        .filter((l) => l.studentId === studentId && l.status === 'SCHEDULED')
        .sort((a, b) => a.scheduledStartUtc.localeCompare(b.scheduledStartUtc)),
      assignments: this.assignments.filter((a) => a.studentId === studentId),
      materials: this.materials.filter((m) => m.cefrLevel === student.cefrLevel || this.assignments.some((a) => a.studentId === studentId && a.materialId === m.id)),
      activeContracts,
      totalRemainingCredits: activeContracts.filter((c) => c.type !== 'MONTHLY_FIXED').reduce((s, c) => s + c.remainingCredits, 0),
      financialHistory: this.invoices.filter((i) => i.studentId === studentId),
    };
  }

  async uploadFile(category: StorageCategory, file: File): Promise<UploadedAsset> {
    await delay(180);
    const maxBytes = 25 * 1024 * 1024;
    if (file.size <= 0 || file.size > maxBytes) {
      throw new DomainApiError({
        status: 400,
        code: 'VALIDATION_ERROR',
        message: 'O arquivo deve ter entre 1 byte e 25 MB.',
      });
    }
    const contentType = file.type || 'application/pdf';
    const folder =
      category === 'MATERIALS'
        ? 'materials'
        : category === 'PAYMENT_PROOFS'
          ? 'payment-proofs'
          : 'attachments';
    const safeName = file.name.replace(/[^A-Za-z0-9._-]+/g, '-');
    const ym = currentYearMonth(this.teacherTz);
    const objectKey = `${folder}/${ym}/${uid()}-${safeName}`;
    const resourceUrl =
      typeof URL !== 'undefined' && typeof URL.createObjectURL === 'function'
        ? URL.createObjectURL(file)
        : `https://my-english-studio-assets.s3.amazonaws.com/${objectKey}`;
    return { objectKey, resourceUrl, contentType };
  }
}
