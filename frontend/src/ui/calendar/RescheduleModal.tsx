import { useEffect, useMemo, useState } from 'react';
import { AlertTriangle, CheckCircle2, Clock, X } from 'lucide-react';
import { evaluateSchedulingConflicts } from '@/domain/conflictEngine';
import type { EnrollmentContract, Lesson, Student } from '@/domain/models';
import {
  durationMinutesBetween,
  formatDateTimeInZone,
  getZonedParts,
  zonedLocalToUtcIso,
} from '@/domain/timezone';

export interface RescheduleModalProps {
  lesson: Lesson;
  student: Student | undefined;
  contracts: EnrollmentContract[];
  allLessons: Lesson[];
  teacherTimeZone: string;
  initialTargetStartUtc?: string;
  initialDurationMinutes?: number;
  onConfirm: (payload: {
    lessonId: string;
    newStartUtc: string;
    newDurationMinutes: number;
    reason: string;
    forceOutOfPolicyOverride: boolean;
  }) => Promise<boolean>;
  onClose: () => void;
}

export function RescheduleModal({
  lesson,
  student,
  contracts,
  allLessons,
  teacherTimeZone,
  initialTargetStartUtc,
  initialDurationMinutes,
  onConfirm,
  onClose,
}: RescheduleModalProps) {
  const initialParts = getZonedParts(initialTargetStartUtc ?? lesson.scheduledStartUtc, teacherTimeZone);
  const [dateKey, setDateKey] = useState(initialParts.dateKey);
  const [timeStr, setTimeStr] = useState(
    `${String(initialParts.hour).padStart(2, '0')}:${String(initialParts.minute).padStart(2, '0')}`,
  );
  const [duration, setDuration] = useState(
    initialDurationMinutes ?? durationMinutesBetween(lesson.scheduledStartUtc, lesson.scheduledEndUtc),
  );
  const [reason, setReason] = useState('');
  const [overridePolicy, setOverridePolicy] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onClose]);

  const targetStartUtc = useMemo(() => {
    const [hStr, mStr] = timeStr.split(':');
    return zonedLocalToUtcIso(dateKey, Number(hStr ?? 9), Number(mStr ?? 0), teacherTimeZone);
  }, [dateKey, timeStr, teacherTimeZone]);

  const targetEndUtc = useMemo(
    () => new Date(new Date(targetStartUtc).getTime() + duration * 60_000).toISOString(),
    [targetStartUtc, duration],
  );

  const preview = useMemo(
    () =>
      evaluateSchedulingConflicts({
        lessonId: lesson.id,
        student,
        activeContracts: contracts,
        allLessons,
        originalStartUtc: lesson.scheduledStartUtc,
        targetStartUtc,
        targetEndUtc,
        teacherTimeZone,
      }),
    [lesson, student, contracts, allLessons, targetStartUtc, targetEndUtc, teacherTimeZone],
  );

  const blockedByOverride = preview.requiresOverride && (!overridePolicy || reason.trim().length < 3);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (preview.hasHardConflict || blockedByOverride) return;
    setSubmitting(true);
    const ok = await onConfirm({
      lessonId: lesson.id,
      newStartUtc: targetStartUtc,
      newDurationMinutes: duration,
      reason: reason.trim(),
      forceOutOfPolicyOverride: overridePolicy,
    });
    setSubmitting(false);
    if (ok) onClose();
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="reschedule-title">
      <form className="modal" onSubmit={handleSubmit}>
        <div className="modal-header">
          <div>
            <h2 id="reschedule-title" style={{ fontSize: 18, fontFamily: 'var(--font-serif)' }}>
              Reagendar aula
            </h2>
            <p className="muted">
              {student?.fullName ?? 'Aluno'} · Atual: {formatDateTimeInZone(lesson.scheduledStartUtc, teacherTimeZone)}
            </p>
          </div>
          <button type="button" className="btn btn-icon" onClick={onClose} aria-label="Fechar modal">
            <X size={16} />
          </button>
        </div>

        <div className="modal-body">
          <div className="form-grid">
            <div className="field">
              <label htmlFor="resched-date">Nova data ({teacherTimeZone})</label>
              <input
                id="resched-date"
                type="date"
                className="input"
                value={dateKey}
                onChange={(e) => setDateKey(e.target.value)}
                required
              />
            </div>
            <div className="field">
              <label htmlFor="resched-time">Novo horário</label>
              <input
                id="resched-time"
                type="time"
                className="input"
                step={900}
                value={timeStr}
                onChange={(e) => setTimeStr(e.target.value)}
                required
              />
            </div>
          </div>

          <div className="field">
            <label htmlFor="resched-duration">Duração (minutos)</label>
            <select
              id="resched-duration"
              className="select"
              value={duration}
              onChange={(e) => setDuration(Number(e.target.value))}
            >
              {[30, 45, 60, 75, 90, 120].map((m) => (
                <option key={m} value={m}>
                  {m} minutos
                </option>
              ))}
            </select>
          </div>

          <div className="muted" style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
            <Clock size={13} />
            UTC enviado ao backend: <code>{targetStartUtc}</code>
          </div>

          {/* Prévia de conflitos em tempo real */}
          {preview.items.length === 0 ? (
            <div className="alert alert-success" role="status">
              <CheckCircle2 size={16} />
              <span>Horário livre e dentro da política do professor.</span>
            </div>
          ) : (
            <div className="stack-sm" role="status">
              {preview.items.map((item) => (
                <div
                  key={item.code}
                  className={`alert ${item.severity === 'error' ? 'alert-danger' : 'alert-warning'}`}
                >
                  <AlertTriangle size={16} style={{ flexShrink: 0, marginTop: 1 }} />
                  <span>{item.message}</span>
                </div>
              ))}
            </div>
          )}

          {preview.requiresOverride && (
            <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: 13 }}>
              <input
                type="checkbox"
                checked={overridePolicy}
                onChange={(e) => setOverridePolicy(e.target.checked)}
              />
              Autorizar reagendamento fora da janela de 24h (registrado em auditoria)
            </label>
          )}

          <div className="field">
            <label htmlFor="resched-reason">
              Motivo / observação {preview.requiresOverride ? '(obrigatório)' : '(opcional)'}
            </label>
            <textarea
              id="resched-reason"
              className="textarea"
              placeholder="Ex.: Solicitação do aluno por viagem de trabalho"
              value={reason}
              onChange={(e) => setReason(e.target.value)}
            />
          </div>
        </div>

        <div className="modal-footer">
          <button type="button" className="btn" onClick={onClose}>
            Cancelar
          </button>
          <button
            type="submit"
            className="btn btn-primary"
            disabled={submitting || preview.hasHardConflict || blockedByOverride}
          >
            {submitting ? 'Salvando...' : 'Confirmar reagendamento'}
          </button>
        </div>
      </form>
    </div>
  );
}
