import { useEffect, useState } from 'react';
import { BookOpen, ExternalLink } from 'lucide-react';
import type { PlatformController } from '@/application/usePlatformController';
import {
  CEFR_META,
  HOMEWORK_STATUS_META,
  LANGUAGE_SKILLS,
  MATERIAL_TYPE_META,
  SKILL_META,
} from '@/domain/badges';
import type { LanguageSkill, StudentProgressTimeline } from '@/domain/models';

export function CurriculumView({ controller }: { controller: PlatformController }) {
  const {
    students,
    materials,
    assignments,
    submitHomework,
    reviewHomework,
    recordAssessment,
    getProgressTimeline,
  } = controller;

  const [selectedStudentId, setSelectedStudentId] = useState(students[0]?.id ?? '');
  const [timeline, setTimeline] = useState<StudentProgressTimeline | null>(null);
  const [skill, setSkill] = useState<LanguageSkill>('SPEAKING');
  const [score, setScore] = useState('7.5');
  const [notes, setNotes] = useState('');

  useEffect(() => {
    if (!selectedStudentId && students[0]) {
      setSelectedStudentId(students[0].id);
    }
  }, [students, selectedStudentId]);

  useEffect(() => {
    if (!selectedStudentId) return;
    void getProgressTimeline(selectedStudentId).then(setTimeline).catch(() => setTimeline(null));
  }, [selectedStudentId, getProgressTimeline]);

  const studentName = (id: string) => students.find((s) => s.id === id)?.fullName ?? 'Aluno';

  const handleAssess = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedStudentId) return;
    const ok = await recordAssessment({
      studentId: selectedStudentId,
      skill,
      score: Number(score),
      rubricNotes: notes,
    });
    if (ok) {
      setNotes('');
      const updated = await getProgressTimeline(selectedStudentId);
      setTimeline(updated);
    }
  };

  return (
    <div className="stack-md">
      {/* Materiais reutilizáveis */}
      <section className="card card-padded stack-sm">
        <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 19 }}>Banco de Materiais</h2>
        <div className="kpi-grid">
          {materials.map((m) => (
            <div key={m.id} className="card card-padded stack-sm" style={{ background: 'var(--bg-canvas)' }}>
              <div className="row-between">
                <span className={CEFR_META[m.cefrLevel].className}>{m.cefrLevel}</span>
                <span className="badge badge-neutral">{MATERIAL_TYPE_META[m.type]}</span>
              </div>
              <strong style={{ fontSize: 13.5 }}>{m.title}</strong>
              {m.description && <p className="muted">{m.description}</p>}
              <a href={m.resourceUrl} target="_blank" rel="noreferrer" className="btn btn-sm" style={{ textDecoration: 'none', width: 'fit-content' }}>
                <BookOpen size={13} /> Abrir <ExternalLink size={12} />
              </a>
            </div>
          ))}
        </div>
      </section>

      {/* Lições de casa */}
      <section className="card table-wrap">
        <div style={{ padding: '14px 18px', borderBottom: '1px solid var(--border-subtle)' }}>
          <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 19 }}>Lições de Casa</h2>
        </div>
        <table className="table">
          <thead>
            <tr>
              <th>Tarefa</th>
              <th>Aluno</th>
              <th>Status</th>
              <th>Ação</th>
            </tr>
          </thead>
          <tbody>
            {assignments.map((hw) => {
              const meta = HOMEWORK_STATUS_META[hw.status];
              return (
                <tr key={hw.id}>
                  <td>
                    <strong>{hw.title}</strong>
                    <div className="muted">{hw.instructions}</div>
                  </td>
                  <td>{studentName(hw.studentId)}</td>
                  <td><span className={meta.className}>{meta.label}</span></td>
                  <td>
                    {hw.status === 'PENDING' && (
                      <button type="button" className="btn btn-sm" onClick={() => submitHomework(hw.id, 'Entregue via painel')}>
                        Marcar entregue
                      </button>
                    )}
                    {hw.status === 'SUBMITTED' && (
                      <button type="button" className="btn btn-sm btn-primary" onClick={() => reviewHomework(hw.id, 'Ótimo trabalho!')}>
                        Corrigir
                      </button>
                    )}
                    {hw.status === 'REVIEWED' && <span className="muted">Concluída</span>}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </section>

      {/* Avaliações e evolução por habilidade */}
      <section className="card card-padded stack-md">
        <div className="row-between">
          <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 19 }}>Avaliação & Evolução Linguística</h2>
          <select
            className="select"
            aria-label="Selecionar aluno para avaliação"
            value={selectedStudentId}
            onChange={(e) => setSelectedStudentId(e.target.value)}
          >
            {students.map((s) => (
              <option key={s.id} value={s.id}>{s.fullName} ({s.cefrLevel})</option>
            ))}
          </select>
        </div>

        <form onSubmit={handleAssess} className="form-grid" style={{ alignItems: 'end' }}>
          <div className="field">
            <label htmlFor="as-skill">Habilidade</label>
            <select id="as-skill" className="select" value={skill} onChange={(e) => setSkill(e.target.value as LanguageSkill)}>
              {LANGUAGE_SKILLS.map((sk) => <option key={sk} value={sk}>{SKILL_META[sk]}</option>)}
            </select>
          </div>
          <div className="field">
            <label htmlFor="as-score">Nota (0.0 – 10.0)</label>
            <input id="as-score" type="number" step="0.1" min="0" max="10" className="input" value={score} onChange={(e) => setScore(e.target.value)} />
          </div>
          <div className="field" style={{ gridColumn: '1 / -1' }}>
            <label htmlFor="as-notes">Rubrica / observações pedagógicas</label>
            <input id="as-notes" className="input" placeholder="Ex.: Excelente uso de conectivos em speaking" value={notes} onChange={(e) => setNotes(e.target.value)} />
          </div>
          <div>
            <button type="submit" className="btn btn-primary">Registrar nota</button>
          </div>
        </form>

        {timeline && timeline.skillSummaries.length > 0 && (
          <div className="kpi-grid">
            {timeline.skillSummaries.map((sum) => (
              <div key={sum.skill} className="card kpi-card" style={{ background: 'var(--bg-canvas)' }}>
                <span className="kpi-label">{SKILL_META[sum.skill]}</span>
                <span className="kpi-value">{sum.latestScore.toFixed(1)}</span>
                <span className="kpi-hint">
                  Média {sum.averageScore.toFixed(2)} · Delta {sum.delta >= 0 ? `+${sum.delta}` : sum.delta}
                </span>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
