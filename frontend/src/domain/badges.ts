import type {
  CefrLevel,
  HomeworkStatus,
  InvoiceStatus,
  LanguageSkill,
  LearningGoal,
  LessonChannel,
  LessonStatus,
  MaterialType,
  StudentStatus,
} from './models';

export interface BadgeMeta {
  label: string;
  className: string;
}

export const CEFR_META: Record<CefrLevel, BadgeMeta> = {
  A1: { label: 'A1', className: 'badge badge-cefr-a' },
  A2: { label: 'A2', className: 'badge badge-cefr-a' },
  B1: { label: 'B1', className: 'badge badge-cefr-b' },
  B2: { label: 'B2', className: 'badge badge-cefr-b' },
  C1: { label: 'C1', className: 'badge badge-cefr-c' },
  C2: { label: 'C2', className: 'badge badge-cefr-c' },
};

export const LESSON_STATUS_META: Record<LessonStatus, BadgeMeta & { cardClass: string }> = {
  SCHEDULED: { label: 'Agendada', className: 'badge badge-scheduled', cardClass: '' },
  COMPLETED: { label: 'Concluída', className: 'badge badge-completed', cardClass: 'status-completed' },
  CANCELLED_ON_TIME: { label: 'Cancelada no prazo', className: 'badge badge-neutral', cardClass: 'status-cancelled' },
  CANCELLED_LATE: { label: 'Cancelada tardia', className: 'badge badge-danger', cardClass: 'status-cancelled' },
  NO_SHOW: { label: 'Falta', className: 'badge badge-warning', cardClass: 'status-no-show' },
  RESCHEDULED: { label: 'Reagendada', className: 'badge badge-neutral', cardClass: 'status-rescheduled' },
};

export const CHANNEL_META: Record<LessonChannel, string> = {
  MEET: 'Google Meet',
  ZOOM: 'Zoom',
  IN_PERSON: 'Presencial',
};

export const STUDENT_STATUS_META: Record<StudentStatus, BadgeMeta> = {
  ACTIVE: { label: 'Ativo', className: 'badge badge-scheduled' },
  PAUSED: { label: 'Pausado', className: 'badge badge-warning' },
  ENDED: { label: 'Encerrado', className: 'badge badge-neutral' },
};

export const GOAL_META: Record<LearningGoal, string> = {
  CONVERSATION: 'Conversação',
  BUSINESS: 'Negócios',
  EXAMS: 'Exames',
  TRAVEL: 'Viagens',
};

export const HOMEWORK_STATUS_META: Record<HomeworkStatus, BadgeMeta> = {
  PENDING: { label: 'Pendente', className: 'badge badge-warning' },
  SUBMITTED: { label: 'Entregue', className: 'badge badge-completed' },
  REVIEWED: { label: 'Corrigida', className: 'badge badge-scheduled' },
};

export const MATERIAL_TYPE_META: Record<MaterialType, string> = {
  LINK: 'Link',
  PDF: 'PDF',
  AUDIO: 'Áudio',
  VOCABULARY: 'Vocabulário',
};

export const INVOICE_STATUS_META: Record<InvoiceStatus, BadgeMeta> = {
  PENDING: { label: 'Pendente', className: 'badge badge-warning' },
  PAID: { label: 'Pago', className: 'badge badge-scheduled' },
  OVERDUE: { label: 'Atrasado', className: 'badge badge-danger' },
  WAIVED: { label: 'Isento', className: 'badge badge-neutral' },
  REFUNDED: { label: 'Estornado', className: 'badge badge-completed' },
};

export const SKILL_META: Record<LanguageSkill, string> = {
  SPEAKING: 'Speaking',
  LISTENING: 'Listening',
  READING: 'Reading',
  WRITING: 'Writing',
  GRAMMAR: 'Grammar',
  VOCABULARY: 'Vocabulary',
};

export const CEFR_LEVELS: CefrLevel[] = ['A1', 'A2', 'B1', 'B2', 'C1', 'C2'];
export const LEARNING_GOALS: LearningGoal[] = ['CONVERSATION', 'BUSINESS', 'EXAMS', 'TRAVEL'];
export const LESSON_CHANNELS: LessonChannel[] = ['MEET', 'ZOOM', 'IN_PERSON'];
export const LANGUAGE_SKILLS: LanguageSkill[] = [
  'SPEAKING',
  'LISTENING',
  'READING',
  'WRITING',
  'GRAMMAR',
  'VOCABULARY',
];
export const COMMON_TIMEZONES = [
  'America/Sao_Paulo',
  'America/Fortaleza',
  'America/Manaus',
  'America/New_York',
  'Europe/London',
  'Europe/Lisbon',
  'Europe/Madrid',
  'UTC',
];
