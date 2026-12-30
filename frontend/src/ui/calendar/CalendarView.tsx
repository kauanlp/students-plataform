import { useMemo, useRef, useState } from 'react';
import {
  AlertTriangle,
  ChevronLeft,
  ChevronRight,
  Plus,
  Video,
} from 'lucide-react';
import type { PlatformController } from '@/application/usePlatformController';
import {
  CEFR_LEVELS,
  CEFR_META,
  CHANNEL_META,
  LESSON_CHANNELS,
  LESSON_STATUS_META,
} from '@/domain/badges';
import {
  evaluateSchedulingConflicts,
  getStudentRemainingCredits,
  type ConflictPreviewResult,
} from '@/domain/conflictEngine';
import {
  DEFAULT_TEACHER_HOURS,
  type CalendarFilters,
  type CalendarViewMode,
  type Lesson,
} from '@/domain/models';
import {
  addDaysToDateKey,
  addMonthsToDateKey,
  durationMinutesBetween,
  formatDateKeyLabel,
  formatTimeInZone,
  getMonthGridDateKeys,
  getZonedParts,
  startOfWeekDateKey,
  zonedLocalToUtcIso,
} from '@/domain/timezone';
import { LessonDetailDrawer } from './LessonDetailDrawer';
import { NewLessonModal } from './NewLessonModal';
import { RescheduleModal } from './RescheduleModal';

const START_HOUR = 7;
const END_HOUR = 22;
const HOUR_HEIGHT = 60; // 1px per minute

interface CalendarViewProps {
  controller: PlatformController;
}

export function CalendarView({ controller }: CalendarViewProps) {
  const {
    students,
    contracts,
    lessons,
    assignments,
    teacherTimeZone,
    loading,
    savingLessonIds,
    loadLessonsForRange,
    rescheduleLessonOptimistic,
    scheduleLesson,
    cancelLesson,
    recordAttendance,
  } = controller;

  const todayKey = getZonedParts(new Date(), teacherTimeZone).dateKey;
  const [viewMode, setViewMode] = useState<CalendarViewMode>(() =>
    typeof window !== 'undefined' && window.innerWidth <= 768 ? 'day' : 'week',
  );
  const [anchorDateKey, setAnchorDateKey] = useState(todayKey);
  const [filters, setFilters] = useState<CalendarFilters>({
    studentId: '',
    cefrLevel: '',
    status: '',
    channel: '',
  });

  const [selectedLessonId, setSelectedLessonId] = useState<string | null>(null);
  const [rescheduleTarget, setRescheduleTarget] = useState<{
    lesson: Lesson;
    targetStartUtc?: string;
    targetDuration?: number;
  } | null>(null);
  const [newLessonSlot, setNewLessonSlot] = useState<{ dateKey?: string; time?: string } | null>(null);

  // Drag & Drop state
  const [draggingLesson, setDraggingLesson] = useState<Lesson | null>(null);
  const [hoverSlot, setHoverSlot] = useState<{
    dateKey: string;
    hour: number;
    preview: ConflictPreviewResult;
  } | null>(null);

  // Duration resize state
  const resizingRef = useRef<{
    lesson: Lesson;
    startY: number;
    initialDuration: number;
  } | null>(null);
  const [resizeDraft, setResizeDraft] = useState<{ lessonId: string; duration: number } | null>(null);
  const resizeDraftRef = useRef<{ lessonId: string; duration: number } | null>(null);

  const studentMap = useMemo(() => new Map(students.map((s) => [s.id, s])), [students]);

  const filteredLessons = useMemo(() => {
    return lessons.filter((lesson) => {
      const student = studentMap.get(lesson.studentId);
      if (filters.studentId && lesson.studentId !== filters.studentId) return false;
      if (filters.cefrLevel && student?.cefrLevel !== filters.cefrLevel) return false;
      if (filters.status && lesson.status !== filters.status) return false;
      if (filters.channel && lesson.channel !== filters.channel) return false;
      return true;
    });
  }, [lessons, studentMap, filters]);

  const visibleDays = useMemo(() => {
    if (viewMode === 'day') return [anchorDateKey];
    const start = startOfWeekDateKey(anchorDateKey);
    return Array.from({ length: 7 }, (_, i) => addDaysToDateKey(start, i));
  }, [viewMode, anchorDateKey]);

  const hours = useMemo(
    () => Array.from({ length: END_HOUR - START_HOUR }, (_, i) => START_HOUR + i),
    [],
  );

  const navigate = (direction: -1 | 1) => {
    setAnchorDateKey((prev) => {
      const next =
        viewMode === 'day'
          ? addDaysToDateKey(prev, direction)
          : viewMode === 'week'
            ? addDaysToDateKey(prev, 7 * direction)
            : addMonthsToDateKey(prev, direction);
      const fromUtc = `${addDaysToDateKey(next, -35)}T00:00:00Z`;
      const toUtc = `${addDaysToDateKey(next, 65)}T23:59:59Z`;
      void loadLessonsForRange(fromUtc, toUtc);
      return next;
    });
  };

  const evaluateDropSlot = (lesson: Lesson, dateKey: string, hour: number): ConflictPreviewResult => {
    const duration = durationMinutesBetween(lesson.scheduledStartUtc, lesson.scheduledEndUtc);
    const targetStartUtc = zonedLocalToUtcIso(dateKey, hour, 0, teacherTimeZone);
    const targetEndUtc = new Date(new Date(targetStartUtc).getTime() + duration * 60_000).toISOString();
    return evaluateSchedulingConflicts({
      lessonId: lesson.id,
      student: studentMap.get(lesson.studentId),
      activeContracts: contracts,
      allLessons: lessons,
      originalStartUtc: lesson.scheduledStartUtc,
      targetStartUtc,
      targetEndUtc,
      teacherTimeZone,
    });
  };

  const handleDrop = async (dateKey: string, hour: number) => {
    if (!draggingLesson) return;
    const lesson = draggingLesson;
    const preview = evaluateDropSlot(lesson, dateKey, hour);
    const targetStartUtc = zonedLocalToUtcIso(dateKey, hour, 0, teacherTimeZone);
    const duration = durationMinutesBetween(lesson.scheduledStartUtc, lesson.scheduledEndUtc);

    setDraggingLesson(null);
    setHoverSlot(null);

    if (preview.hasHardConflict || preview.requiresOverride) {
      // Abre modal de confirmação exibindo os alertas/justificativa obrigatória
      setRescheduleTarget({ lesson, targetStartUtc, targetDuration: duration });
      return;
    }

    await rescheduleLessonOptimistic({
      lessonId: lesson.id,
      newStartUtc: targetStartUtc,
      newDurationMinutes: duration,
      reason: 'Reagendado via calendário (drag-and-drop)',
    });
  };

  const startResize = (e: React.PointerEvent, lesson: Lesson) => {
    e.stopPropagation();
    e.preventDefault();
    const initialDuration = durationMinutesBetween(lesson.scheduledStartUtc, lesson.scheduledEndUtc);
    resizingRef.current = { lesson, startY: e.clientY, initialDuration };
    const initialDraft = { lessonId: lesson.id, duration: initialDuration };
    resizeDraftRef.current = initialDraft;
    setResizeDraft(initialDraft);

    const onMove = (ev: PointerEvent) => {
      if (!resizingRef.current) return;
      const deltaMinutes = Math.round((ev.clientY - resizingRef.current.startY) / 15) * 15;
      const nextDuration = Math.min(180, Math.max(30, resizingRef.current.initialDuration + deltaMinutes));
      const nextDraft = { lessonId: lesson.id, duration: nextDuration };
      resizeDraftRef.current = nextDraft;
      setResizeDraft(nextDraft);
    };

    const onUp = () => {
      window.removeEventListener('pointermove', onMove);
      window.removeEventListener('pointerup', onUp);
      const current = resizingRef.current;
      const draft = resizeDraftRef.current;
      resizingRef.current = null;
      resizeDraftRef.current = null;
      setResizeDraft(null);
      if (current && draft && draft.duration !== current.initialDuration) {
        void rescheduleLessonOptimistic({
          lessonId: current.lesson.id,
          newStartUtc: current.lesson.scheduledStartUtc,
          newDurationMinutes: draft.duration,
          reason: `Ajuste de duração (${draft.duration} min)`,
        });
      }
    };

    window.addEventListener('pointermove', onMove);
    window.addEventListener('pointerup', onUp);
  };

  const selectedLesson = lessons.find((l) => l.id === selectedLessonId) ?? null;
  const monthCells = useMemo(() => getMonthGridDateKeys(anchorDateKey), [anchorDateKey]);

  const gridTemplate =
    visibleDays.length === 1
      ? '58px minmax(0, 1fr)'
      : `64px repeat(${visibleDays.length}, minmax(145px, 1fr))`;

  return (
    <div className="stack-md">
      {/* Toolbar */}
      <div className="calendar-toolbar">
        <div className="toolbar-group">
          <button type="button" className="btn btn-icon" onClick={() => navigate(-1)} aria-label="Período anterior">
            <ChevronLeft size={16} />
          </button>
          <button type="button" className="btn btn-sm" onClick={() => setAnchorDateKey(todayKey)}>
            Hoje
          </button>
          <button type="button" className="btn btn-icon" onClick={() => navigate(1)} aria-label="Próximo período">
            <ChevronRight size={16} />
          </button>
          <strong style={{ fontFamily: 'var(--font-serif)', fontSize: 18, marginLeft: 4 }}>
            {viewMode === 'day'
              ? formatDateKeyLabel(anchorDateKey, { weekday: true, monthShort: true })
              : `${formatDateKeyLabel(visibleDays[0]!, { monthShort: true })} — ${formatDateKeyLabel(visibleDays[visibleDays.length - 1]!, { monthShort: true })}`}
          </strong>
        </div>

        <div className="toolbar-group">
          <div className="segmented" role="tablist" aria-label="Modo de visualização">
            {(['day', 'week', 'month'] as CalendarViewMode[]).map((mode) => (
              <button
                key={mode}
                type="button"
                role="tab"
                aria-selected={viewMode === mode}
                className={viewMode === mode ? 'active' : ''}
                onClick={() => setViewMode(mode)}
              >
                {mode === 'day' ? 'Dia' : mode === 'week' ? 'Semana' : 'Mês'}
              </button>
            ))}
          </div>
          <button type="button" className="btn btn-primary" onClick={() => setNewLessonSlot({ dateKey: anchorDateKey })}>
            <Plus size={15} /> Nova aula
          </button>
        </div>
      </div>

      {/* Filters + Grid Card */}
      <section className="card">
        <div className="calendar-filters">
          <select
            className="select"
            aria-label="Filtrar por aluno"
            value={filters.studentId}
            onChange={(e) => setFilters((f) => ({ ...f, studentId: e.target.value }))}
          >
            <option value="">Todos os alunos</option>
            {students.map((s) => (
              <option key={s.id} value={s.id}>{s.fullName}</option>
            ))}
          </select>

          <select
            className="select"
            aria-label="Filtrar por nível CEFR"
            value={filters.cefrLevel}
            onChange={(e) => setFilters((f) => ({ ...f, cefrLevel: e.target.value }))}
          >
            <option value="">Todos os níveis</option>
            {CEFR_LEVELS.map((lvl) => (
              <option key={lvl} value={lvl}>{lvl}</option>
            ))}
          </select>

          <select
            className="select"
            aria-label="Filtrar por status"
            value={filters.status}
            onChange={(e) => setFilters((f) => ({ ...f, status: e.target.value }))}
          >
            <option value="">Todos os status</option>
            {Object.entries(LESSON_STATUS_META).map(([key, meta]) => (
              <option key={key} value={key}>{meta.label}</option>
            ))}
          </select>

          <select
            className="select"
            aria-label="Filtrar por canal"
            value={filters.channel}
            onChange={(e) => setFilters((f) => ({ ...f, channel: e.target.value }))}
          >
            <option value="">Todos os canais</option>
            {LESSON_CHANNELS.map((c) => (
              <option key={c} value={c}>{CHANNEL_META[c]}</option>
            ))}
          </select>

          {(filters.studentId || filters.cefrLevel || filters.status || filters.channel) && (
            <button
              type="button"
              className="btn btn-sm"
              onClick={() => setFilters({ studentId: '', cefrLevel: '', status: '', channel: '' })}
            >
              Limpar filtros
            </button>
          )}
        </div>

        {loading ? (
          <div style={{ padding: 20 }} className="stack-sm">
            {[1, 2, 3, 4].map((i) => (
              <div key={i} className="skeleton" style={{ height: 52 }} />
            ))}
          </div>
        ) : viewMode === 'month' ? (
          <div className="calendar-grid-wrapper">
            <div className="month-grid">
            {['Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb', 'Dom'].map((d) => (
              <div key={d} className="calendar-day-header" style={{ background: 'var(--bg-sidebar)', fontWeight: 600 }}>
                {d}
              </div>
            ))}
            {monthCells.map((cell) => {
              const dayLessons = filteredLessons.filter(
                (l) => getZonedParts(l.scheduledStartUtc, teacherTimeZone).dateKey === cell.dateKey,
              );
              return (
                <div
                  key={cell.dateKey}
                  className={`month-cell ${!cell.inMonth ? 'other-month' : ''} ${cell.dateKey === todayKey ? 'today' : ''}`}
                  title="Clique para agendar aula neste dia"
                  onClick={() => setNewLessonSlot({ dateKey: cell.dateKey, time: '10:00' })}
                >
                  <span style={{ fontSize: 12, fontWeight: cell.dateKey === todayKey ? 700 : 500 }}>
                    {Number(cell.dateKey.slice(8))}
                  </span>
                  {dayLessons.map((lesson) => {
                    const st = studentMap.get(lesson.studentId);
                    return (
                      <button
                        key={lesson.id}
                        type="button"
                        className="month-pill"
                        onClick={(e) => {
                          e.stopPropagation();
                          setSelectedLessonId(lesson.id);
                        }}
                      >
                        {formatTimeInZone(lesson.scheduledStartUtc, teacherTimeZone)} · {st?.fullName.split(' ')[0] ?? 'Aluno'}
                      </button>
                    );
                  })}
                </div>
              );
            })}
            </div>
          </div>
        ) : (
          <div className="calendar-grid-wrapper">
            <div className="calendar-header-row" style={{ gridTemplateColumns: gridTemplate }}>
              <div className="calendar-time-gutter-header">{teacherTimeZone.split('/')[1] ?? 'UTC'}</div>
              {visibleDays.map((dk) => (
                <div key={dk} className={`calendar-day-header ${dk === todayKey ? 'today' : ''}`}>
                  <div className="calendar-day-name">
                    {formatDateKeyLabel(dk, { weekday: true }).split(',')[0]}
                  </div>
                  <div className="calendar-day-number">{Number(dk.slice(8))}</div>
                </div>
              ))}
            </div>

            <div className="calendar-body" style={{ gridTemplateColumns: gridTemplate }}>
              {hours.map((hour) => (
                <div key={hour} style={{ display: 'contents' }}>
                  <div className="calendar-time-label" style={{ height: HOUR_HEIGHT }}>
                    {String(hour).padStart(2, '0')}:00
                  </div>
                  {visibleDays.map((dk) => {
                    const isOff = hour < DEFAULT_TEACHER_HOURS.startHour || hour >= DEFAULT_TEACHER_HOURS.endHour;
                    const isHover = hoverSlot?.dateKey === dk && hoverSlot?.hour === hour;
                    const dropClass = isHover
                      ? hoverSlot.preview.severity === 'error'
                        ? 'drop-error'
                        : hoverSlot.preview.severity === 'warning'
                          ? 'drop-warning'
                          : 'drop-valid'
                      : '';

                    const slotLessons = filteredLessons.filter((l) => {
                      const p = getZonedParts(l.scheduledStartUtc, teacherTimeZone);
                      return p.dateKey === dk && p.hour === hour;
                    });

                    return (
                      <div
                        key={`${dk}-${hour}`}
                        data-testid={`slot-${dk}-${hour}`}
                        className={`calendar-slot ${isOff ? 'off-hours' : ''} ${dropClass}`}
                        style={{ height: HOUR_HEIGHT }}
                        title={`Clique para agendar em ${formatDateKeyLabel(dk, { weekday: true })} às ${String(hour).padStart(2, '0')}:00`}
                        onClick={() =>
                          setNewLessonSlot({
                            dateKey: dk,
                            time: `${String(hour).padStart(2, '0')}:00`,
                          })
                        }
                        onDragOver={(e) => {
                          if (!draggingLesson) return;
                          e.preventDefault();
                          if (hoverSlot?.dateKey !== dk || hoverSlot?.hour !== hour) {
                            setHoverSlot({
                              dateKey: dk,
                              hour,
                              preview: evaluateDropSlot(draggingLesson, dk, hour),
                            });
                          }
                        }}
                        onDragLeave={() => {
                          if (hoverSlot?.dateKey === dk && hoverSlot?.hour === hour) {
                            setHoverSlot(null);
                          }
                        }}
                        onDrop={(e) => {
                          e.preventDefault();
                          void handleDrop(dk, hour);
                        }}
                      >
                        {slotLessons.map((lesson) => {
                          const student = studentMap.get(lesson.studentId);
                          const startParts = getZonedParts(lesson.scheduledStartUtc, teacherTimeZone);
                          const duration =
                            resizeDraft?.lessonId === lesson.id
                              ? resizeDraft.duration
                              : durationMinutesBetween(lesson.scheduledStartUtc, lesson.scheduledEndUtc);
                          const heightPx = Math.max(40, (duration / 60) * HOUR_HEIGHT - 4);
                          const topPx = (startParts.minute / 60) * HOUR_HEIGHT + 2;
                          const statusMeta = LESSON_STATUS_META[lesson.status];
                          const creditInfo = student
                            ? getStudentRemainingCredits(student.id, contracts)
                            : null;
                          const isSaving = savingLessonIds.has(lesson.id);

                          return (
                            <div
                              key={lesson.id}
                              role="button"
                              tabIndex={0}
                              draggable={lesson.status === 'SCHEDULED'}
                              onDragStart={(e) => {
                                e.dataTransfer.setData('text/plain', lesson.id);
                                setDraggingLesson(lesson);
                              }}
                              onDragEnd={() => {
                                setDraggingLesson(null);
                                setHoverSlot(null);
                              }}
                              onClick={(e) => {
                                e.stopPropagation();
                                setSelectedLessonId(lesson.id);
                              }}
                              onKeyDown={(e) => {
                                if (e.key === 'Enter' || e.key === ' ') {
                                  e.preventDefault();
                                  setSelectedLessonId(lesson.id);
                                } else if (e.key.toLowerCase() === 'r' && lesson.status === 'SCHEDULED') {
                                  e.preventDefault();
                                  setRescheduleTarget({ lesson });
                                }
                              }}
                              className={`lesson-card ${statusMeta.cardClass} ${isSaving ? 'saving' : ''}`}
                              style={{ top: topPx, height: heightPx }}
                              aria-label={`${student?.fullName ?? 'Aluno'} ${formatTimeInZone(lesson.scheduledStartUtc, teacherTimeZone)} ${statusMeta.label}`}
                            >
                              <div className="lesson-card-title">
                                {student?.fullName ?? 'Aluno'}
                              </div>
                              <div className="lesson-card-meta">
                                <span>{formatTimeInZone(lesson.scheduledStartUtc, teacherTimeZone)}</span>
                                {student && (
                                  <span className={CEFR_META[student.cefrLevel].className} style={{ fontSize: 10, padding: '0 5px' }}>
                                    {student.cefrLevel}
                                  </span>
                                )}
                                <Video size={11} aria-hidden="true" />
                                {creditInfo?.hasTrackedContract && (
                                  <span>· {creditInfo.remaining} cr.</span>
                                )}
                                {isSaving && <span>· salvando…</span>}
                              </div>
                              {lesson.status === 'SCHEDULED' && (
                                <div
                                  className="resize-handle"
                                  title="Arraste para ajustar a duração"
                                  onPointerDown={(e) => startResize(e, lesson)}
                                />
                              )}
                            </div>
                          );
                        })}
                      </div>
                    );
                  })}
                </div>
              ))}
            </div>

            {hoverSlot && draggingLesson && (
              <div
                className={`preview-banner alert ${
                  hoverSlot.preview.severity === 'error'
                    ? 'alert-danger'
                    : hoverSlot.preview.severity === 'warning'
                      ? 'alert-warning'
                      : 'alert-success'
                }`}
              >
                <AlertTriangle size={15} />
                <span>
                  {hoverSlot.preview.items.length === 0
                    ? `Soltar em ${formatDateKeyLabel(hoverSlot.dateKey, { weekday: true })} às ${String(hoverSlot.hour).padStart(2, '0')}:00 — horário livre`
                    : hoverSlot.preview.items.map((i) => i.message).join(' · ')}
                </span>
              </div>
            )}
          </div>
        )}
      </section>

      {selectedLesson && (
        <LessonDetailDrawer
          key={selectedLesson.id}
          lesson={selectedLesson}
          student={studentMap.get(selectedLesson.studentId)}
          contracts={contracts}
          assignments={assignments}
          teacherTimeZone={teacherTimeZone}
          onClose={() => setSelectedLessonId(null)}
          onOpenReschedule={(lesson) => {
            setSelectedLessonId(null);
            setRescheduleTarget({ lesson });
          }}
          onCancelLesson={async (lessonId, reason) => {
            await cancelLesson({ lessonId, reason });
          }}
          onRecordAttendance={async (lessonId, status, summary) => {
            await recordAttendance({ lessonId, attendanceStatus: status, postLessonSummary: summary });
          }}
        />
      )}

      {rescheduleTarget && (
        <RescheduleModal
          lesson={rescheduleTarget.lesson}
          student={studentMap.get(rescheduleTarget.lesson.studentId)}
          contracts={contracts}
          allLessons={lessons}
          teacherTimeZone={teacherTimeZone}
          initialTargetStartUtc={rescheduleTarget.targetStartUtc}
          initialDurationMinutes={rescheduleTarget.targetDuration}
          onConfirm={rescheduleLessonOptimistic}
          onClose={() => setRescheduleTarget(null)}
        />
      )}

      {newLessonSlot && (
        <NewLessonModal
          students={students}
          contracts={contracts}
          allLessons={lessons}
          teacherTimeZone={teacherTimeZone}
          initialDateKey={newLessonSlot.dateKey ?? anchorDateKey}
          initialTime={newLessonSlot.time}
          onCreate={scheduleLesson}
          onClose={() => setNewLessonSlot(null)}
        />
      )}
    </div>
  );
}
