import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  DomainApiError,
  type EnrollmentContract,
  type Invoice,
  type Lesson,
  type LessonAssignment,
  type Material,
  type MonthlyRevenueSummary,
  type Student,
  type StudentPortalView,
  type StudentProgressTimeline,
  type StudentStatus,
} from '@/domain/models';
import { addDaysToDateKey, currentYearMonth, getZonedParts } from '@/domain/timezone';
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
} from '@/infrastructure/apiPort';
import { HttpPlatformApiAdapter, resolveConfiguredApiBaseUrl } from '@/infrastructure/httpApiAdapter';
import { InMemoryDemoApiAdapter } from '@/infrastructure/demoApiAdapter';

function resolveInitialApiMode(): 'demo' | 'http' {
  const explicitMode = import.meta.env.VITE_DEFAULT_API_MODE;
  if (explicitMode === 'http' || explicitMode === 'demo') {
    return explicitMode;
  }
  const configuredUrl = import.meta.env.VITE_API_BASE_URL?.trim();
  if (configuredUrl && /^https?:\/\//i.test(configuredUrl)) {
    return 'http';
  }
  return 'demo';
}

export interface ToastMessage {
  id: string;
  kind: 'success' | 'error' | 'info';
  title: string;
  detail?: string;
}

export function usePlatformController(
  teacherTimeZone = import.meta.env.VITE_TEACHER_TIMEZONE?.trim() || 'America/Sao_Paulo',
) {
  const [apiMode, setApiMode] = useState<'demo' | 'http'>(resolveInitialApiMode);
  const demoAdapterRef = useRef<InMemoryDemoApiAdapter | null>(null);
  if (!demoAdapterRef.current) {
    demoAdapterRef.current = new InMemoryDemoApiAdapter();
  }

  const api: PlatformApiPort = useMemo(
    () =>
      apiMode === 'http'
        ? new HttpPlatformApiAdapter(resolveConfiguredApiBaseUrl(), teacherTimeZone)
        : demoAdapterRef.current!,
    [apiMode, teacherTimeZone],
  );

  const [loading, setLoading] = useState(true);
  const [students, setStudents] = useState<Student[]>([]);
  const [contracts, setContracts] = useState<EnrollmentContract[]>([]);
  const [lessons, setLessons] = useState<Lesson[]>([]);
  const [materials, setMaterials] = useState<Material[]>([]);
  const [assignments, setAssignments] = useState<LessonAssignment[]>([]);
  const [invoices, setInvoices] = useState<Invoice[]>([]);
  const [revenue, setRevenue] = useState<MonthlyRevenueSummary | null>(null);
  const [billingMonth, setBillingMonth] = useState<string>(() => currentYearMonth(teacherTimeZone));
  const [savingLessonIds, setSavingLessonIds] = useState<Set<string>>(new Set());
  const [toasts, setToasts] = useState<ToastMessage[]>([]);
  const loadSeqRef = useRef(0);
  const loadedRangeRef = useRef<{ fromUtc: string; toUtc: string } | null>(null);

  const pushToast = useCallback((kind: ToastMessage['kind'], title: string, detail?: string) => {
    const id = crypto.randomUUID();
    setToasts((prev) => [...prev.slice(-3), { id, kind, title, detail }]);
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 4500);
  }, []);

  const dismissToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const reportError = useCallback(
    (err: unknown, fallback: string) => {
      if (err instanceof DomainApiError) {
        pushToast('error', `${err.code} (${err.status})`, err.message);
      } else if (err instanceof Error) {
        pushToast('error', fallback, err.message);
      } else {
        pushToast('error', fallback);
      }
    },
    [pushToast],
  );

  const loadAll = useCallback(async () => {
    const seq = ++loadSeqRef.current;
    setLoading(true);
    try {
      const todayKey = getZonedParts(new Date(), teacherTimeZone).dateKey;
      const fromUtc = `${addDaysToDateKey(todayKey, -35)}T00:00:00Z`;
      const toUtc = `${addDaysToDateKey(todayKey, 65)}T23:59:59Z`;
      const month = currentYearMonth(teacherTimeZone);

      const [studentList, lessonList, materialList, invoiceList, rev] = await Promise.all([
        api.listStudents(),
        api.listLessons(fromUtc, toUtc),
        api.listMaterials(),
        api.listInvoices({ month }),
        api.getMonthlyRevenue(month, 'BRL'),
      ]);

      if (seq !== loadSeqRef.current) return;

      loadedRangeRef.current = { fromUtc, toUtc };
      setBillingMonth(month);
      setStudents(studentList);
      setLessons(lessonList);
      setMaterials(materialList);
      setInvoices(invoiceList);
      setRevenue(rev);

      const [contractLists, portalLists] = await Promise.all([
        Promise.all(studentList.map((s) => api.listContracts(s.id).catch(() => []))),
        Promise.all(studentList.map((s) => api.getStudentPortal(s.id).catch(() => null))),
      ]);

      if (seq !== loadSeqRef.current) return;

      setContracts(contractLists.flat());
      setAssignments(portalLists.flatMap((p) => p?.assignments ?? []));
    } catch (err) {
      if (seq !== loadSeqRef.current) return;
      loadedRangeRef.current = null;
      setStudents([]);
      setContracts([]);
      setLessons([]);
      setMaterials([]);
      setAssignments([]);
      setInvoices([]);
      setRevenue(null);
      reportError(err, 'Erro ao carregar dados da plataforma');
    } finally {
      if (seq === loadSeqRef.current) {
        setLoading(false);
      }
    }
  }, [api, reportError, teacherTimeZone]);

  useEffect(() => {
    void loadAll();
    return () => {
      loadSeqRef.current += 1;
    };
  }, [loadAll]);

  const loadLessonsForRange = useCallback(
    async (fromUtc: string, toUtc: string) => {
      const current = loadedRangeRef.current;
      if (current && fromUtc >= current.fromUtc && toUtc <= current.toUtc) return;
      const expandedFrom = current && current.fromUtc < fromUtc ? current.fromUtc : fromUtc;
      const expandedTo = current && current.toUtc > toUtc ? current.toUtc : toUtc;
      try {
        const fetched = await api.listLessons(expandedFrom, expandedTo);
        loadedRangeRef.current = { fromUtc: expandedFrom, toUtc: expandedTo };
        setLessons(fetched);
      } catch (err) {
        reportError(err, 'Erro ao carregar aulas do período');
      }
    },
    [api, reportError],
  );

  /**
   * Reagendamento OTIMISTA:
   * 1. Atualiza imediatamente o card na grade com estado "saving"
   * 2. Chama o backend (UTC Instant)
   * 3. Em sucesso, reconcilia com a resposta canônica do servidor
   * 4. Em erro (ex: 409 Conflict / 422), faz ROLLBACK automático e exibe o erro de domínio
   */
  const rescheduleLessonOptimistic = useCallback(
    async (input: RescheduleLessonInput): Promise<boolean> => {
      const original = lessons.find((l) => l.id === input.lessonId);
      if (!original) return false;

      const duration =
        input.newDurationMinutes ??
        Math.round(
          (new Date(original.scheduledEndUtc).getTime() - new Date(original.scheduledStartUtc).getTime()) / 60_000,
        );
      const optimisticEndUtc = new Date(new Date(input.newStartUtc).getTime() + duration * 60_000).toISOString();

      setSavingLessonIds((prev) => new Set(prev).add(input.lessonId));
      setLessons((prev) =>
        prev.map((l) =>
          l.id === input.lessonId
            ? { ...l, scheduledStartUtc: input.newStartUtc, scheduledEndUtc: optimisticEndUtc }
            : l,
        ),
      );

      try {
        const replacement = await api.rescheduleLesson(input);
        setLessons((prev) =>
          prev
            .map((l) => (l.id === input.lessonId ? { ...l, status: 'RESCHEDULED' as const } : l))
            .concat(replacement),
        );
        pushToast('success', 'Aula reagendada', 'Horário sincronizado em UTC com o servidor.');
        return true;
      } catch (err) {
        // Rollback apenas da aula afetada (QA-10)
        setLessons((prev) => prev.map((l) => (l.id === original.id ? original : l)));
        reportError(err, 'Reagendamento desfeito');
        return false;
      } finally {
        setSavingLessonIds((prev) => {
          const next = new Set(prev);
          next.delete(input.lessonId);
          return next;
        });
      }
    },
    [api, lessons, pushToast, reportError],
  );

  const scheduleLesson = useCallback(
    async (input: ScheduleLessonInput) => {
      try {
        const created = await api.scheduleLesson(input);
        setLessons((prev) => [...prev, created]);
        const updatedContracts = await api.listContracts(input.studentId);
        setContracts((prev) => [...prev.filter((c) => c.studentId !== input.studentId), ...updatedContracts]);
        pushToast('success', 'Aula agendada');
        return created;
      } catch (err) {
        reportError(err, 'Não foi possível agendar a aula');
        return null;
      }
    },
    [api, pushToast, reportError],
  );

  const cancelLesson = useCallback(
    async (input: CancelLessonInput) => {
      try {
        const updated = await api.cancelLesson(input);
        setLessons((prev) => prev.map((l) => (l.id === updated.id ? updated : l)));
        const updatedContracts = await api.listContracts(updated.studentId);
        setContracts((prev) => [...prev.filter((c) => c.studentId !== updated.studentId), ...updatedContracts]);
        pushToast('success', 'Aula cancelada', updated.status === 'CANCELLED_ON_TIME' ? 'No prazo.' : 'Cancelamento tardio.');
        return updated;
      } catch (err) {
        reportError(err, 'Erro ao cancelar aula');
        return null;
      }
    },
    [api, pushToast, reportError],
  );

  const recordAttendance = useCallback(
    async (input: RecordAttendanceInput) => {
      try {
        const updated = await api.recordAttendance(input);
        setLessons((prev) => prev.map((l) => (l.id === updated.id ? updated : l)));
        pushToast('success', 'Presença registrada');
        return updated;
      } catch (err) {
        reportError(err, 'Erro ao registrar presença');
        return null;
      }
    },
    [api, pushToast, reportError],
  );

  const registerStudent = useCallback(
    async (input: RegisterStudentInput) => {
      try {
        const created = await api.registerStudent(input);
        setStudents((prev) => [created, ...prev]);
        pushToast('success', 'Aluno cadastrado', created.fullName);
        return created;
      } catch (err) {
        reportError(err, 'Erro ao cadastrar aluno');
        return null;
      }
    },
    [api, pushToast, reportError],
  );

  const updateStudentStatus = useCallback(
    async (studentId: string, status: StudentStatus) => {
      try {
        const updated = await api.updateStudentStatus(studentId, status);
        setStudents((prev) => prev.map((s) => (s.id === studentId ? updated : s)));
        pushToast('success', 'Status atualizado');
      } catch (err) {
        reportError(err, 'Erro ao atualizar status');
      }
    },
    [api, pushToast, reportError],
  );

  const refreshRevenue = useCallback(
    async (month?: string) => {
      const targetMonth = month ?? billingMonth;
      const rev = await api.getMonthlyRevenue(targetMonth, 'BRL');
      setRevenue(rev);
    },
    [api, billingMonth],
  );

  const loadInvoices = useCallback(
    async (filters?: ListInvoicesFilters) => {
      const targetMonth = filters?.month ?? billingMonth;
      try {
        const [invoiceList, rev] = await Promise.all([
          api.listInvoices({ ...filters, month: filters?.month }),
          api.getMonthlyRevenue(targetMonth, 'BRL'),
        ]);
        setBillingMonth(targetMonth);
        setInvoices(invoiceList);
        setRevenue(rev);
      } catch (err) {
        reportError(err, 'Erro ao carregar faturas');
      }
    },
    [api, billingMonth, reportError],
  );

  const createContract = useCallback(
    async (
      studentId: string,
      input: CreateContractInput,
      options?: { generateInvoiceNow?: boolean; referenceMonth?: string; customDueDate?: string; customDescription?: string },
    ) => {
      try {
        const ct = await api.createContract(studentId, input);
        setContracts((prev) => [ct, ...prev]);
        if (options?.generateInvoiceNow) {
          const refMonth = options.referenceMonth ?? billingMonth;
          const inv = await api.generateInvoice({
            contractId: ct.id,
            referenceMonth: refMonth,
            customDueDate: options.customDueDate,
            customDescription: options.customDescription,
          });
          setInvoices((prev) => [inv, ...prev]);
          await refreshRevenue(refMonth);
          pushToast('success', 'Contrato e cobrança criados');
        } else {
          pushToast('success', 'Contrato adicionado');
        }
        return ct;
      } catch (err) {
        reportError(err, 'Erro ao criar contrato');
        return null;
      }
    },
    [api, billingMonth, pushToast, refreshRevenue, reportError],
  );

  const adjustCredits = useCallback(
    async (contractId: string, delta: number, reason: string) => {
      try {
        const updated = await api.adjustCredits(contractId, delta, reason);
        setContracts((prev) => prev.map((c) => (c.id === updated.id ? updated : c)));
        pushToast('success', 'Saldo de créditos atualizado', `${delta > 0 ? '+' : ''}${delta} cr.`);
        return updated;
      } catch (err) {
        reportError(err, 'Erro ao ajustar créditos');
        return null;
      }
    },
    [api, pushToast, reportError],
  );

  const registerMaterial = useCallback(
    async (input: RegisterMaterialInput) => {
      try {
        const mat = await api.registerMaterial(input);
        setMaterials((prev) => [mat, ...prev]);
        pushToast('success', 'Material adicionado');
        return mat;
      } catch (err) {
        reportError(err, 'Erro ao salvar material');
        return null;
      }
    },
    [api, pushToast, reportError],
  );

  const assignHomework = useCallback(
    async (input: AssignHomeworkInput) => {
      try {
        const hw = await api.assignHomework(input);
        setAssignments((prev) => [hw, ...prev]);
        pushToast('success', 'Lição atribuída');
        return hw;
      } catch (err) {
        reportError(err, 'Erro ao atribuir lição');
        return null;
      }
    },
    [api, pushToast, reportError],
  );

  const submitHomework = useCallback(
    async (assignmentId: string, notes: string) => {
      try {
        const hw = await api.submitHomework(assignmentId, notes);
        setAssignments((prev) => prev.map((a) => (a.id === assignmentId ? hw : a)));
        pushToast('success', 'Lição entregue');
      } catch (err) {
        reportError(err, 'Erro ao entregar lição');
      }
    },
    [api, pushToast, reportError],
  );

  const reviewHomework = useCallback(
    async (assignmentId: string, feedback: string) => {
      try {
        const hw = await api.reviewHomework(assignmentId, feedback);
        setAssignments((prev) => prev.map((a) => (a.id === assignmentId ? hw : a)));
        pushToast('success', 'Lição corrigida');
      } catch (err) {
        reportError(err, 'Erro ao corrigir lição');
      }
    },
    [api, pushToast, reportError],
  );

  const recordAssessment = useCallback(
    async (input: RecordAssessmentInput) => {
      try {
        await api.recordAssessment(input);
        pushToast('success', 'Avaliação registrada');
        return true;
      } catch (err) {
        reportError(err, 'Erro ao registrar avaliação');
        return false;
      }
    },
    [api, pushToast, reportError],
  );

  const getProgressTimeline = useCallback(
    (studentId: string): Promise<StudentProgressTimeline> => api.getProgressTimeline(studentId),
    [api],
  );

  const getStudentPortal = useCallback(
    (studentId: string): Promise<StudentPortalView> => api.getStudentPortal(studentId),
    [api],
  );

  const generateInvoice = useCallback(
    async (input: GenerateInvoiceInput) => {
      try {
        const inv = await api.generateInvoice(input);
        setInvoices((prev) => [inv, ...prev]);
        await refreshRevenue(input.referenceMonth);
        pushToast('success', 'Cobrança gerada');
        return inv;
      } catch (err) {
        reportError(err, 'Erro ao gerar cobrança');
        return null;
      }
    },
    [api, pushToast, refreshRevenue, reportError],
  );

  const payInvoice = useCallback(
    async (input: PayInvoiceInput) => {
      try {
        const inv = await api.payInvoice(input);
        setInvoices((prev) => prev.map((i) => (i.id === inv.id ? inv : i)));
        await refreshRevenue();
        pushToast('success', 'Pagamento confirmado');
      } catch (err) {
        reportError(err, 'Erro ao baixar fatura');
      }
    },
    [api, pushToast, refreshRevenue, reportError],
  );

  const waiveInvoice = useCallback(
    async (invoiceId: string, reason: string) => {
      try {
        const inv = await api.waiveInvoice(invoiceId, reason);
        setInvoices((prev) => prev.map((i) => (i.id === inv.id ? inv : i)));
        await refreshRevenue();
        pushToast('success', 'Fatura isentada');
      } catch (err) {
        reportError(err, 'Erro ao isentar fatura');
      }
    },
    [api, pushToast, refreshRevenue, reportError],
  );

  const refundInvoice = useCallback(
    async (invoiceId: string, reason: string) => {
      try {
        const inv = await api.refundInvoice(invoiceId, reason);
        setInvoices((prev) => prev.map((i) => (i.id === inv.id ? inv : i)));
        await refreshRevenue();
        pushToast('success', 'Fatura estornada');
      } catch (err) {
        reportError(err, 'Erro ao estornar fatura');
      }
    },
    [api, pushToast, refreshRevenue, reportError],
  );

  const uploadFile = useCallback(
    async (category: StorageCategory, file: File): Promise<UploadedAsset | null> => {
      try {
        const uploaded = await api.uploadFile(category, file);
        pushToast('success', 'Arquivo enviado ao S3', file.name);
        return uploaded;
      } catch (err) {
        reportError(err, 'Erro ao enviar arquivo');
        return null;
      }
    },
    [api, pushToast, reportError],
  );

  return {
    apiMode,
    setApiMode,
    teacherTimeZone,
    loading,
    students,
    contracts,
    lessons,
    materials,
    assignments,
    invoices,
    revenue,
    billingMonth,
    savingLessonIds,
    toasts,
    dismissToast,
    reload: loadAll,
    loadLessonsForRange,
    loadInvoices,
    rescheduleLessonOptimistic,
    scheduleLesson,
    cancelLesson,
    recordAttendance,
    registerStudent,
    updateStudentStatus,
    createContract,
    adjustCredits,
    registerMaterial,
    assignHomework,
    submitHomework,
    reviewHomework,
    recordAssessment,
    getProgressTimeline,
    getStudentPortal,
    generateInvoice,
    payInvoice,
    waiveInvoice,
    refundInvoice,
    uploadFile,
  };
}

export type PlatformController = ReturnType<typeof usePlatformController>;
