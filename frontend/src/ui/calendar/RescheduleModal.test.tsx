import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import type { Lesson, Student } from '@/domain/models';
import { RescheduleModal } from './RescheduleModal';

const student: Student = {
  id: 'st-1',
  fullName: 'Ana Clara',
  email: 'ana@test.com',
  phone: null,
  cefrLevel: 'B2',
  learningGoal: 'BUSINESS',
  timezone: 'America/Sao_Paulo',
  preferredChannel: 'MEET',
  status: 'ACTIVE',
  createdAt: '2026-06-01T00:00:00Z',
  updatedAt: '2026-06-01T00:00:00Z',
};

const futureLesson = (id: string, hoursAhead: number): Lesson => {
  const start = new Date(Date.now() + hoursAhead * 3_600_000);
  start.setUTCMinutes(0, 0, 0);
  const end = new Date(start.getTime() + 60 * 60_000);
  return {
    id,
    studentId: student.id,
    classGroupId: null,
    contractId: null,
    scheduledStartUtc: start.toISOString(),
    scheduledEndUtc: end.toISOString(),
    channel: 'MEET',
    meetingUrl: null,
    status: 'SCHEDULED',
    attendanceStatus: 'PENDING',
    postLessonSummary: null,
    recurrenceSeriesId: null,
    creditConsumed: true,
  };
};

describe('RescheduleModal', () => {
  it('disables confirmation when target slot conflicts with another active lesson', () => {
    const moving = futureLesson('ls-a', 72);
    const occupying = futureLesson('ls-b', 96);

    render(
      <RescheduleModal
        lesson={moving}
        student={student}
        contracts={[]}
        allLessons={[moving, occupying]}
        teacherTimeZone="America/Sao_Paulo"
        initialTargetStartUtc={occupying.scheduledStartUtc}
        onConfirm={vi.fn().mockResolvedValue(true)}
        onClose={vi.fn()}
      />,
    );

    expect(screen.getByText(/Conflito de horário/i)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /Confirmar reagendamento/i })).toBeDisabled();
  });

  it('requires override checkbox and reason for out-of-policy reschedule (< 24h)', async () => {
    const user = userEvent.setup();
    const soon = futureLesson('ls-soon', 6);
    const targetStartUtc = new Date(Date.now() + 96 * 3_600_000).toISOString();
    const onConfirm = vi.fn().mockResolvedValue(true);

    render(
      <RescheduleModal
        lesson={soon}
        student={student}
        contracts={[]}
        allLessons={[soon]}
        teacherTimeZone="America/Sao_Paulo"
        initialTargetStartUtc={targetStartUtc}
        onConfirm={onConfirm}
        onClose={vi.fn()}
      />,
    );

    const confirmBtn = screen.getByRole('button', { name: /Confirmar reagendamento/i });
    expect(confirmBtn).toBeDisabled();

    await user.click(screen.getByRole('checkbox'));
    await user.type(screen.getByLabelText(/Motivo/i), 'Emergência médica');
    expect(confirmBtn).toBeEnabled();

    await user.click(confirmBtn);
    expect(onConfirm).toHaveBeenCalledTimes(1);
    expect(onConfirm).toHaveBeenCalledWith(
      expect.objectContaining({
        lessonId: 'ls-soon',
        forceOutOfPolicyOverride: true,
        reason: 'Emergência médica',
      }),
    );
  });
});
