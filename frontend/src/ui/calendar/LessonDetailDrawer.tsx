import { useState } from 'react';
import { CalendarClock, Check, ExternalLink, Video, X } from 'lucide-react';
import {
  CEFR_META,
  CHANNEL_META,
  GOAL_META,
  HOMEWORK_STATUS_META,
  LESSON_STATUS_META,
} from '@/domain/badges';
import { getStudentRemainingCredits } from '@/domain/conflictEngine';
import type {
  AttendanceStatus,
  EnrollmentContract,
  Lesson,
  LessonAssignment,
  Student,
} from '@/domain/models';
import { formatDateTimeInZone, formatTimeInZone } from '@/domain/timezone';

interface LessonDetailDrawerProps {
  lesson: Lesson;
  student: Student | undefined;
  contracts: EnrollmentContract[];
  assignments: LessonAssignment[];
  teacherTimeZone: string;
  onClose: () => void;
  onOpenReschedule: (lesson: Lesson) => void;
  onCancelLesson: (lessonId: string, reason: string) => Promise<void>;
  onRecordAttendance: (lessonId: string, status: AttendanceStatus, summary: string) => Promise<void>;
}

export function LessonDetailDrawer({
  lesson,
  student,
  contracts,
  assignments,
  teacherTimeZone,
  onClose,
  onOpenReschedule,
  onCancelLesson,
  onRecordAttendance,
}: LessonDetailDrawerProps) {
  const [summary, setSummary] = useState(lesson.postLessonSummary ?? '');
  const [cancelReason, setCancelReason] = useState('');
  const [showCancel, setShowCancel] = useState(false);

  const statusMeta = LESSON_STATUS_META[lesson.status];
  const cefrMeta = student ? CEFR_META[student.cefrLevel] : null;
  const creditInfo = student ? getStudentRemainingCredits(student.id, contracts) : null;
  const studentAssignments = assignments.filter((a) => a.studentId === lesson.studentId);

  return (
    <div className="overlay-backdrop" onClick={onClose}>
      <aside
        className="drawer"
        role="dialog"
        aria-modal="true"
        aria-label="Detalhes da aula"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="drawer-header">
          <div>
            <h2 style={{ fontSize: 19, fontFamily: 'var(--font-serif)' }}>
              {student?.fullName ?? 'Aluno'}
            </h2>
            <div style={{ display: 'flex', gap: 6, marginTop: 4, flexWrap: 'wrap' }}>
              {cefrMeta && <span className={cefrMeta.className}>{cefrMeta.label}</span>}
              <span className={statusMeta.className}>{statusMeta.label}</span>
              <span className="badge badge-neutral">{CHANNEL_META[lesson.channel]}</span>
            </div>
          </div>
          <button type="button" className="btn btn-icon" onClick={onClose} aria-label="Fechar painel">
            <X size={16} />
          </button>
        </div>

        <div className="drawer-body">
          <div className="card card-padded stack-sm" style={{ background: 'var(--bg-canvas)' }}>
            <div className="row-between">
              <span className="muted">Horário (professor · {teacherTimeZone})</span>
              <strong>{formatDateTimeInZone(lesson.scheduledStartUtc, teacherTimeZone)}</strong>
            </div>
            {student && student.timezone !== teacherTimeZone && (
              <div className="row-between">
                <span className="muted">Horário do aluno ({student.timezone})</span>
                <span>{formatTimeInZone(lesson.scheduledStartUtc, student.timezone)}</span>
              </div>
            )}
            <div className="row-between">
              <span className="muted">Objetivo</span>
              <span>{student ? GOAL_META[student.learningGoal] : '—'}</span>
            </div>
            <div className="row-between">
              <span className="muted">Saldo de créditos</span>
              <strong>
                {creditInfo?.hasTrackedContract ? `${creditInfo.remaining} restante(s)` : 'Mensalidade fixa'}
              </strong>
            </div>
          </div>

          {lesson.meetingUrl && (
            <a
              href={lesson.meetingUrl}
              target="_blank"
              rel="noreferrer"
              className="btn"
              style={{ textDecoration: 'none', justifyContent: 'space-between' }}
            >
              <span style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <Video size={15} /> Abrir sala da aula ({CHANNEL_META[lesson.channel]})
              </span>
              <ExternalLink size={14} />
            </a>
          )}

          {lesson.status === 'SCHEDULED' && (
            <>
              <div className="toolbar-group">
                <button
                  type="button"
                  className="btn btn-primary"
                  onClick={() => onOpenReschedule(lesson)}
                >
                  <CalendarClock size={15} /> Reagendar
                </button>
                <button
                  type="button"
                  className="btn btn-danger"
                  onClick={() => setShowCancel((v) => !v)}
                >
                  Cancelar aula
                </button>
              </div>

              {showCancel && (
                <div className="card card-padded stack-sm" style={{ borderColor: 'var(--status-danger-border)' }}>
                  <div className="field">
                    <label htmlFor="cancel-reason">Motivo do cancelamento</label>
                    <input
                      id="cancel-reason"
                      className="input"
                      placeholder="Ex.: Imprevisto pessoal"
                      value={cancelReason}
                      onChange={(e) => setCancelReason(e.target.value)}
                    />
                  </div>
                  <button
                    type="button"
                    className="btn btn-danger btn-sm"
                    onClick={async () => {
                      await onCancelLesson(lesson.id, cancelReason || 'Cancelado pelo professor');
                      onClose();
                    }}
                  >
                    Confirmar cancelamento
                  </button>
                </div>
              )}

              <hr className="divider" />

              <div className="stack-sm">
                <h3 style={{ fontSize: 14 }}>Presença e resumo pós-aula</h3>
                <div className="field">
                  <label htmlFor="post-summary">Resumo / vocabulário trabalhado</label>
                  <textarea
                    id="post-summary"
                    className="textarea"
                    placeholder="Tópicos abordados, pontos de melhoria e próximos passos..."
                    value={summary}
                    onChange={(e) => setSummary(e.target.value)}
                  />
                </div>
                <div className="toolbar-group">
                  <button
                    type="button"
                    className="btn btn-sm"
                    onClick={() => onRecordAttendance(lesson.id, 'PRESENT', summary)}
                  >
                    <Check size={14} /> Presente
                  </button>
                  <button
                    type="button"
                    className="btn btn-sm"
                    onClick={() => onRecordAttendance(lesson.id, 'MAKEUP', summary)}
                  >
                    Reposição
                  </button>
                  <button
                    type="button"
                    className="btn btn-sm"
                    onClick={() => onRecordAttendance(lesson.id, 'ABSENT', summary)}
                  >
                    Falta
                  </button>
                </div>
              </div>
            </>
          )}

          {lesson.postLessonSummary && lesson.status !== 'SCHEDULED' && (
            <div className="stack-sm">
              <h3 style={{ fontSize: 14 }}>Resumo pós-aula</h3>
              <p className="muted" style={{ fontSize: 13 }}>{lesson.postLessonSummary}</p>
            </div>
          )}

          <hr className="divider" />

          <div className="stack-sm">
            <h3 style={{ fontSize: 14 }}>Lições de casa do aluno</h3>
            {studentAssignments.length === 0 ? (
              <p className="muted">Nenhuma tarefa pendente para este aluno.</p>
            ) : (
              studentAssignments.map((hw) => {
                const hwMeta = HOMEWORK_STATUS_META[hw.status];
                return (
                  <div key={hw.id} className="card card-padded stack-sm">
                    <div className="row-between">
                      <strong style={{ fontSize: 13 }}>{hw.title}</strong>
                      <span className={hwMeta.className}>{hwMeta.label}</span>
                    </div>
                    <p className="muted">{hw.instructions}</p>
                  </div>
                );
              })
            )}
          </div>
        </div>
      </aside>
    </div>
  );
}
