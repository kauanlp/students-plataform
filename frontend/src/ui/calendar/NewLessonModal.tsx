import { useMemo, useState } from 'react';
import { AlertTriangle, CheckCircle2, X } from 'lucide-react';
import { CHANNEL_META, LESSON_CHANNELS } from '@/domain/badges';
import { evaluateSchedulingConflicts, getStudentRemainingCredits } from '@/domain/conflictEngine';
import type { EnrollmentContract, Lesson, LessonChannel, Student } from '@/domain/models';
import { getZonedParts, zonedLocalToUtcIso } from '@/domain/timezone';

interface NewLessonModalProps {
  students: Student[];
  contracts: EnrollmentContract[];
  allLessons: Lesson[];
  teacherTimeZone: string;
  initialDateKey?: string;
  initialTime?: string;
  onCreate: (input: {
    studentId: string;
    startUtc: string;
    durationMinutes: number;
    channel: LessonChannel;
    meetingUrl?: string;
  }) => Promise<Lesson | null>;
  onClose: () => void;
}

export function NewLessonModal({
  students,
  contracts,
  allLessons,
  teacherTimeZone,
  initialDateKey,
  initialTime,
  onCreate,
  onClose,
}: NewLessonModalProps) {
  const defaultStudent = students.find((s) => s.status === 'ACTIVE') ?? students[0];
  const todayKey = initialDateKey ?? getZonedParts(new Date(Date.now() + 86_400_000), teacherTimeZone).dateKey;

  const [studentId, setStudentId] = useState(defaultStudent?.id ?? '');
  const [dateKey, setDateKey] = useState(todayKey);
  const [timeStr, setTimeStr] = useState(initialTime ?? '10:00');
  const [duration, setDuration] = useState(60);
  const [channel, setChannel] = useState<LessonChannel>(defaultStudent?.preferredChannel ?? 'MEET');
  const [meetingUrl, setMeetingUrl] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const selectedStudent = students.find((s) => s.id === studentId);
  const creditInfo = selectedStudent ? getStudentRemainingCredits(selectedStudent.id, contracts) : null;

  const targetStartUtc = useMemo(() => {
    const [h, m] = timeStr.split(':').map(Number);
    return zonedLocalToUtcIso(dateKey, h ?? 10, m ?? 0, teacherTimeZone);
  }, [dateKey, timeStr, teacherTimeZone]);

  const targetEndUtc = useMemo(
    () => new Date(new Date(targetStartUtc).getTime() + duration * 60_000).toISOString(),
    [targetStartUtc, duration],
  );

  const preview = useMemo(
    () =>
      evaluateSchedulingConflicts({
        student: selectedStudent,
        activeContracts: contracts,
        allLessons,
        targetStartUtc,
        targetEndUtc,
        teacherTimeZone,
        isNewLesson: true,
      }),
    [selectedStudent, contracts, allLessons, targetStartUtc, targetEndUtc, teacherTimeZone],
  );

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!studentId || preview.hasHardConflict) return;
    const rawUrl = meetingUrl.trim();
    const normalizedMeetingUrl = rawUrl
      ? /^https?:\/\//i.test(rawUrl)
        ? rawUrl
        : `https://${rawUrl}`
      : undefined;
    setSubmitting(true);
    const created = await onCreate({
      studentId,
      startUtc: targetStartUtc,
      durationMinutes: duration,
      channel,
      meetingUrl: normalizedMeetingUrl,
    });
    setSubmitting(false);
    if (created) onClose();
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="new-lesson-title">
      <form className="modal" onSubmit={handleSubmit}>
        <div className="modal-header">
          <h2 id="new-lesson-title" style={{ fontSize: 18, fontFamily: 'var(--font-serif)' }}>
            Agendar nova aula
          </h2>
          <button type="button" className="btn btn-icon" onClick={onClose} aria-label="Fechar modal">
            <X size={16} />
          </button>
        </div>

        <div className="modal-body">
          <div className="field">
            <label htmlFor="nl-student">Aluno</label>
            <select
              id="nl-student"
              className="select"
              value={studentId}
              onChange={(e) => {
                setStudentId(e.target.value);
                const st = students.find((s) => s.id === e.target.value);
                if (st) setChannel(st.preferredChannel);
              }}
            >
              {students.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.fullName} ({s.cefrLevel}) — {s.status === 'ACTIVE' ? 'Ativo' : s.status}
                </option>
              ))}
            </select>
            {creditInfo?.hasTrackedContract && (
              <span className="muted">Saldo de créditos do aluno: <strong>{creditInfo.remaining}</strong></span>
            )}
          </div>

          <div className="form-grid">
            <div className="field">
              <label htmlFor="nl-date">Data ({teacherTimeZone})</label>
              <input id="nl-date" type="date" className="input" value={dateKey} onChange={(e) => setDateKey(e.target.value)} required />
            </div>
            <div className="field">
              <label htmlFor="nl-time">Horário</label>
              <input id="nl-time" type="time" className="input" step={900} value={timeStr} onChange={(e) => setTimeStr(e.target.value)} required />
            </div>
          </div>

          <div className="form-grid">
            <div className="field">
              <label htmlFor="nl-duration">Duração</label>
              <select id="nl-duration" className="select" value={duration} onChange={(e) => setDuration(Number(e.target.value))}>
                {[30, 45, 60, 90, 120].map((m) => (
                  <option key={m} value={m}>{m} minutos</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label htmlFor="nl-channel">Canal</label>
              <select id="nl-channel" className="select" value={channel} onChange={(e) => setChannel(e.target.value as LessonChannel)}>
                {LESSON_CHANNELS.map((c) => (
                  <option key={c} value={c}>{CHANNEL_META[c]}</option>
                ))}
              </select>
            </div>
          </div>

          {channel !== 'IN_PERSON' && (
            <div className="field">
              <label htmlFor="nl-url">Link da aula (opcional)</label>
              <input
                id="nl-url"
                type="text"
                className="input"
                placeholder="https://meet.google.com/... ou meet.google.com/..."
                value={meetingUrl}
                onChange={(e) => setMeetingUrl(e.target.value)}
              />
            </div>
          )}

          {preview.items.length === 0 ? (
            <div className="alert alert-success">
              <CheckCircle2 size={16} />
              <span>Horário disponível e saldo válido.</span>
            </div>
          ) : (
            <div className="stack-sm">
              {preview.items.map((item) => (
                <div key={item.code} className={`alert ${item.severity === 'error' ? 'alert-danger' : 'alert-warning'}`}>
                  <AlertTriangle size={16} style={{ flexShrink: 0, marginTop: 1 }} />
                  <span>{item.message}</span>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="modal-footer">
          <button type="button" className="btn" onClick={onClose}>Cancelar</button>
          <button type="submit" className="btn btn-primary" disabled={submitting || preview.hasHardConflict}>
            {submitting ? 'Agendando...' : 'Agendar aula'}
          </button>
        </div>
      </form>
    </div>
  );
}
