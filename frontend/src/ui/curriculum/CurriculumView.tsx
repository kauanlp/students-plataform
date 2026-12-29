import { useEffect, useState } from 'react';
import { BookOpen, ExternalLink, Plus, Upload, X } from 'lucide-react';
import type { PlatformController } from '@/application/usePlatformController';
import {
  CEFR_LEVELS,
  CEFR_META,
  HOMEWORK_STATUS_META,
  LANGUAGE_SKILLS,
  MATERIAL_TYPE_META,
  SKILL_META,
} from '@/domain/badges';
import type {
  CefrLevel,
  LanguageSkill,
  LessonAssignment,
  MaterialType,
  StudentProgressTimeline,
} from '@/domain/models';

const MATERIAL_TYPES: MaterialType[] = ['LINK', 'PDF', 'AUDIO', 'VOCABULARY'];

export function CurriculumView({ controller }: { controller: PlatformController }) {
  const {
    students,
    materials,
    assignments,
    registerMaterial,
    assignHomework,
    submitHomework,
    reviewHomework,
    recordAssessment,
    getProgressTimeline,
    uploadFile,
  } = controller;

  const [selectedStudentId, setSelectedStudentId] = useState(students[0]?.id ?? '');
  const [timeline, setTimeline] = useState<StudentProgressTimeline | null>(null);
  const [skill, setSkill] = useState<LanguageSkill>('SPEAKING');
  const [score, setScore] = useState('7.5');
  const [notes, setNotes] = useState('');
  const [assessmentError, setAssessmentError] = useState<string | null>(null);

  // Novo material modal (QA-03)
  const [showMaterialModal, setShowMaterialModal] = useState(false);
  const [matTitle, setMatTitle] = useState('');
  const [matType, setMatType] = useState<MaterialType>('LINK');
  const [matUrl, setMatUrl] = useState('');
  const [matCefr, setMatCefr] = useState<CefrLevel>('B1');
  const [matTags, setMatTags] = useState('');
  const [matDesc, setMatDesc] = useState('');
  const [uploadingMatFile, setUploadingMatFile] = useState(false);

  // Nova lição modal (QA-04)
  const [showAssignModal, setShowAssignModal] = useState(false);
  const [hwStudentId, setHwStudentId] = useState('');
  const [hwMaterialId, setHwMaterialId] = useState('');
  const [hwTitle, setHwTitle] = useState('');
  const [hwInstructions, setHwInstructions] = useState('');
  const [hwDueAt, setHwDueAt] = useState('');

  // Mini-modal para entrega / correção (QA-18)
  const [hwAction, setHwAction] = useState<{
    mode: 'submit' | 'review';
    assignment: LessonAssignment;
  } | null>(null);
  const [hwActionText, setHwActionText] = useState('');

  // QA-09: reset selectedStudentId when switching modes / student list changes
  useEffect(() => {
    if (students.length === 0) {
      if (selectedStudentId) setSelectedStudentId('');
      setTimeline(null);
      return;
    }
    if (!selectedStudentId || !students.some((s) => s.id === selectedStudentId)) {
      setSelectedStudentId(students[0]!.id);
    }
  }, [students, selectedStudentId]);

  useEffect(() => {
    if (!selectedStudentId) {
      setTimeline(null);
      return;
    }
    let cancelled = false;
    void getProgressTimeline(selectedStudentId)
      .then((res) => {
        if (!cancelled) setTimeline(res);
      })
      .catch(() => {
        if (!cancelled) setTimeline(null);
      });
    return () => {
      cancelled = true;
    };
  }, [selectedStudentId, getProgressTimeline]);

  const studentName = (id: string) => students.find((s) => s.id === id)?.fullName ?? 'Aluno';

  const handleAssess = async (e: React.FormEvent) => {
    e.preventDefault();
    setAssessmentError(null);
    if (!selectedStudentId) {
      setAssessmentError('Selecione um aluno para registrar a avaliação.');
      return;
    }
    const numericScore = Number(score);
    if (!Number.isFinite(numericScore) || numericScore < 0 || numericScore > 10) {
      setAssessmentError('A nota deve ser um número entre 0.0 e 10.0.');
      return;
    }
    if (!notes.trim()) {
      setAssessmentError('Informe as observações pedagógicas / rubrica.');
      return;
    }
    const ok = await recordAssessment({
      studentId: selectedStudentId,
      skill,
      score: numericScore,
      rubricNotes: notes.trim(),
    });
    if (ok) {
      setNotes('');
      const updated = await getProgressTimeline(selectedStudentId).catch(() => null);
      setTimeline(updated);
    }
  };

  const handleCreateMaterial = async (e: React.FormEvent) => {
    e.preventDefault();
    const rawUrl = matUrl.trim();
    const normalizedUrl = rawUrl && !/^https?:\/\//i.test(rawUrl) ? `https://${rawUrl}` : rawUrl;
    const tags = matTags
      .split(',')
      .map((t) => t.trim())
      .filter(Boolean);
    const created = await registerMaterial({
      title: matTitle.trim(),
      type: matType,
      resourceUrl: normalizedUrl,
      cefrLevel: matCefr,
      tags,
      description: matDesc.trim() || undefined,
    });
    if (created) {
      setMatTitle('');
      setMatUrl('');
      setMatTags('');
      setMatDesc('');
      setShowMaterialModal(false);
    }
  };

  const openAssignModal = () => {
    setHwStudentId(selectedStudentId || students[0]?.id || '');
    setHwMaterialId('');
    setHwTitle('');
    setHwInstructions('');
    setHwDueAt('');
    setShowAssignModal(true);
  };

  const handleCreateAssignment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!hwStudentId) return;
    const created = await assignHomework({
      studentId: hwStudentId,
      materialId: hwMaterialId || undefined,
      title: hwTitle.trim(),
      instructions: hwInstructions.trim(),
      dueAt: hwDueAt ? `${hwDueAt}T23:59:00Z` : undefined,
    });
    if (created) {
      setShowAssignModal(false);
    }
  };

  const handleHwActionSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!hwAction) return;
    const text = hwActionText.trim();
    if (!text) return;
    if (hwAction.mode === 'submit') {
      await submitHomework(hwAction.assignment.id, text);
    } else {
      await reviewHomework(hwAction.assignment.id, text);
    }
    setHwAction(null);
    setHwActionText('');
  };

  return (
    <div className="stack-md">
      {/* Materiais reutilizáveis */}
      <section className="card card-padded stack-sm">
        <div className="row-between">
          <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 19 }}>Banco de Materiais</h2>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => setShowMaterialModal(true)}>
            <Plus size={14} /> Novo material
          </button>
        </div>
        {materials.length === 0 ? (
          <p className="muted" style={{ padding: '12px 0' }}>
            Nenhum material cadastrado. Clique em &ldquo;Novo material&rdquo; para adicionar links, PDFs ou áudios.
          </p>
        ) : (
          <div className="kpi-grid">
            {materials.map((m) => (
              <div key={m.id} className="card card-padded stack-sm" style={{ background: 'var(--bg-canvas)' }}>
                <div className="row-between">
                  <span className={CEFR_META[m.cefrLevel].className}>{m.cefrLevel}</span>
                  <span className="badge badge-neutral">{MATERIAL_TYPE_META[m.type]}</span>
                </div>
                <strong style={{ fontSize: 13.5 }}>{m.title}</strong>
                {m.description && <p className="muted">{m.description}</p>}
                {m.tags.length > 0 && (
                  <div className="toolbar-group" style={{ flexWrap: 'wrap', gap: 4 }}>
                    {m.tags.map((tag) => (
                      <span key={tag} className="badge badge-neutral" style={{ fontSize: 10.5 }}>#{tag}</span>
                    ))}
                  </div>
                )}
                <a href={m.resourceUrl} target="_blank" rel="noreferrer" className="btn btn-sm" style={{ textDecoration: 'none', width: 'fit-content' }}>
                  <BookOpen size={13} /> Abrir <ExternalLink size={12} />
                </a>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* Lições de casa */}
      <section className="card table-wrap">
        <div className="row-between" style={{ padding: '14px 18px', borderBottom: '1px solid var(--border-subtle)' }}>
          <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 19 }}>Lições de Casa</h2>
          <button
            type="button"
            className="btn btn-primary btn-sm"
            onClick={openAssignModal}
            disabled={students.length === 0}
          >
            <Plus size={14} /> Atribuir lição
          </button>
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
            {assignments.length === 0 ? (
              <tr>
                <td colSpan={4} style={{ textAlign: 'center', padding: 24 }} className="muted">
                  Nenhuma lição atribuída ainda. Clique em &ldquo;Atribuir lição&rdquo; para criar uma tarefa.
                </td>
              </tr>
            ) : (
              assignments.map((hw) => {
                const meta = HOMEWORK_STATUS_META[hw.status];
                return (
                  <tr key={hw.id}>
                    <td>
                      <strong>{hw.title}</strong>
                      <div className="muted">{hw.instructions}</div>
                      {hw.submissionNotes && (
                        <div className="muted" style={{ fontSize: 11.5 }}>Entrega: {hw.submissionNotes}</div>
                      )}
                      {hw.teacherFeedback && (
                        <div className="muted" style={{ fontSize: 11.5 }}>Feedback: {hw.teacherFeedback}</div>
                      )}
                    </td>
                    <td>{studentName(hw.studentId)}</td>
                    <td><span className={meta.className}>{meta.label}</span></td>
                    <td>
                      {hw.status === 'PENDING' && (
                        <button
                          type="button"
                          className="btn btn-sm"
                          onClick={() => {
                            setHwAction({ mode: 'submit', assignment: hw });
                            setHwActionText('');
                          }}
                        >
                          Marcar entregue
                        </button>
                      )}
                      {hw.status === 'SUBMITTED' && (
                        <button
                          type="button"
                          className="btn btn-sm btn-primary"
                          onClick={() => {
                            setHwAction({ mode: 'review', assignment: hw });
                            setHwActionText('');
                          }}
                        >
                          Corrigir
                        </button>
                      )}
                      {hw.status === 'REVIEWED' && <span className="muted">Concluída</span>}
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </section>

      {/* Avaliações e evolução por habilidade */}
      <section className="card card-padded stack-md">
        <div className="row-between">
          <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 19 }}>Avaliação &amp; Evolução Linguística</h2>
          <select
            className="select"
            aria-label="Selecionar aluno para avaliação"
            value={selectedStudentId}
            onChange={(e) => setSelectedStudentId(e.target.value)}
            disabled={students.length === 0}
          >
            {students.length === 0 ? (
              <option value="">Nenhum aluno disponível</option>
            ) : (
              students.map((s) => (
                <option key={s.id} value={s.id}>{s.fullName} ({s.cefrLevel})</option>
              ))
            )}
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
            <input
              id="as-score"
              type="number"
              step="0.1"
              min="0"
              max="10"
              required
              className="input"
              value={score}
              onChange={(e) => setScore(e.target.value)}
            />
          </div>
          <div className="field" style={{ gridColumn: '1 / -1' }}>
            <label htmlFor="as-notes">Rubrica / observações pedagógicas *</label>
            <input
              id="as-notes"
              className="input"
              required
              placeholder="Ex.: Excelente uso de conectivos em speaking"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
            />
          </div>
          {assessmentError && (
            <div className="alert alert-danger" style={{ gridColumn: '1 / -1' }}>
              {assessmentError}
            </div>
          )}
          <div>
            <button type="submit" className="btn btn-primary" disabled={!selectedStudentId}>
              Registrar nota
            </button>
          </div>
        </form>

        {timeline && timeline.skillSummaries.length > 0 ? (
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
        ) : (
          <p className="muted">Nenhuma avaliação registrada para este aluno ainda.</p>
        )}
      </section>

      {/* Modal: Novo material (QA-03) */}
      {showMaterialModal && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="new-mat-title">
          <form className="modal" onSubmit={handleCreateMaterial}>
            <div className="modal-header">
              <h2 id="new-mat-title" style={{ fontFamily: 'var(--font-serif)', fontSize: 18 }}>Novo material</h2>
              <button type="button" className="btn btn-icon" onClick={() => setShowMaterialModal(false)} aria-label="Fechar">
                <X size={16} />
              </button>
            </div>
            <div className="modal-body">
              <div className="field">
                <label htmlFor="mat-title">Título</label>
                <input id="mat-title" className="input" required value={matTitle} onChange={(e) => setMatTitle(e.target.value)} />
              </div>
              <div className="form-grid">
                <div className="field">
                  <label htmlFor="mat-type">Tipo</label>
                  <select id="mat-type" className="select" value={matType} onChange={(e) => setMatType(e.target.value as MaterialType)}>
                    {MATERIAL_TYPES.map((t) => <option key={t} value={t}>{MATERIAL_TYPE_META[t]}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label htmlFor="mat-cefr">Nível CEFR</label>
                  <select id="mat-cefr" className="select" value={matCefr} onChange={(e) => setMatCefr(e.target.value as CefrLevel)}>
                    {CEFR_LEVELS.map((l) => <option key={l} value={l}>{l}</option>)}
                  </select>
                </div>
              </div>
              <div className="field">
                <div className="row-between">
                  <label htmlFor="mat-url">URL do recurso ou arquivo S3</label>
                  <label className="btn btn-sm" style={{ cursor: uploadingMatFile ? 'wait' : 'pointer' }}>
                    <Upload size={13} /> {uploadingMatFile ? 'Enviando ao S3…' : 'Enviar arquivo (S3)'}
                    <input
                      type="file"
                      accept=".pdf,audio/*,image/*,video/*,.txt"
                      style={{ display: 'none' }}
                      disabled={uploadingMatFile}
                      onChange={async (e) => {
                        const file = e.target.files?.[0];
                        e.target.value = '';
                        if (!file) return;
                        setUploadingMatFile(true);
                        const uploaded = await uploadFile('MATERIALS', file);
                        setUploadingMatFile(false);
                        if (uploaded) {
                          setMatUrl(uploaded.resourceUrl);
                          if (!matTitle.trim()) {
                            setMatTitle(file.name.replace(/\.[^.]+$/, ''));
                          }
                          if (file.type === 'application/pdf') setMatType('PDF');
                          else if (file.type.startsWith('audio/')) setMatType('AUDIO');
                        }
                      }}
                    />
                  </label>
                </div>
                <input id="mat-url" className="input" required placeholder="https://... ou envie um PDF/áudio ao S3" value={matUrl} onChange={(e) => setMatUrl(e.target.value)} />
              </div>
              <div className="field">
                <label htmlFor="mat-tags">Tags (separadas por vírgula)</label>
                <input id="mat-tags" className="input" placeholder="business, speaking, grammar" value={matTags} onChange={(e) => setMatTags(e.target.value)} />
              </div>
              <div className="field">
                <label htmlFor="mat-desc">Descrição (opcional)</label>
                <input id="mat-desc" className="input" value={matDesc} onChange={(e) => setMatDesc(e.target.value)} />
              </div>
            </div>
            <div className="modal-footer">
              <button type="button" className="btn" onClick={() => setShowMaterialModal(false)}>Cancelar</button>
              <button type="submit" className="btn btn-primary">Salvar material</button>
            </div>
          </form>
        </div>
      )}

      {/* Modal: Atribuir lição (QA-04) */}
      {showAssignModal && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="new-hw-title">
          <form className="modal" onSubmit={handleCreateAssignment}>
            <div className="modal-header">
              <h2 id="new-hw-title" style={{ fontFamily: 'var(--font-serif)', fontSize: 18 }}>Atribuir lição</h2>
              <button type="button" className="btn btn-icon" onClick={() => setShowAssignModal(false)} aria-label="Fechar">
                <X size={16} />
              </button>
            </div>
            <div className="modal-body">
              <div className="field">
                <label htmlFor="hw-student">Aluno</label>
                <select id="hw-student" className="select" required value={hwStudentId} onChange={(e) => setHwStudentId(e.target.value)}>
                  {students.map((s) => (
                    <option key={s.id} value={s.id}>{s.fullName} ({s.cefrLevel})</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label htmlFor="hw-material">Material de apoio (opcional)</label>
                <select id="hw-material" className="select" value={hwMaterialId} onChange={(e) => setHwMaterialId(e.target.value)}>
                  <option value="">Nenhum</option>
                  {materials.map((m) => (
                    <option key={m.id} value={m.id}>{m.title} ({m.cefrLevel})</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label htmlFor="hw-title">Título</label>
                <input id="hw-title" className="input" required value={hwTitle} onChange={(e) => setHwTitle(e.target.value)} />
              </div>
              <div className="field">
                <label htmlFor="hw-instructions">Instruções</label>
                <textarea id="hw-instructions" className="input" rows={3} required value={hwInstructions} onChange={(e) => setHwInstructions(e.target.value)} />
              </div>
              <div className="field">
                <label htmlFor="hw-due">Prazo de entrega (opcional)</label>
                <input id="hw-due" type="date" className="input" value={hwDueAt} onChange={(e) => setHwDueAt(e.target.value)} />
              </div>
            </div>
            <div className="modal-footer">
              <button type="button" className="btn" onClick={() => setShowAssignModal(false)}>Cancelar</button>
              <button type="submit" className="btn btn-primary">Atribuir lição</button>
            </div>
          </form>
        </div>
      )}

      {/* Modal: Entrega / Correção de lição (QA-18) */}
      {hwAction && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="hw-action-title">
          <form className="modal" onSubmit={handleHwActionSubmit}>
            <div className="modal-header">
              <h2 id="hw-action-title" style={{ fontFamily: 'var(--font-serif)', fontSize: 18 }}>
                {hwAction.mode === 'submit' ? 'Registrar entrega' : 'Corrigir lição'}
              </h2>
              <button type="button" className="btn btn-icon" onClick={() => setHwAction(null)} aria-label="Fechar">
                <X size={16} />
              </button>
            </div>
            <div className="modal-body">
              <p className="muted" style={{ fontSize: 13 }}>{hwAction.assignment.title}</p>
              <div className="field">
                <label htmlFor="hw-action-text">
                  {hwAction.mode === 'submit' ? 'Nota de entrega' : 'Feedback pedagógico'}
                </label>
                <textarea
                  id="hw-action-text"
                  className="input"
                  rows={3}
                  required
                  placeholder={
                    hwAction.mode === 'submit'
                      ? 'Ex.: Aluno enviou áudio e redação por e-mail'
                      : 'Ex.: Ótima argumentação; revisar uso de artigos'
                  }
                  value={hwActionText}
                  onChange={(e) => setHwActionText(e.target.value)}
                />
              </div>
            </div>
            <div className="modal-footer">
              <button type="button" className="btn" onClick={() => setHwAction(null)}>Cancelar</button>
              <button type="submit" className="btn btn-primary">
                {hwAction.mode === 'submit' ? 'Confirmar entrega' : 'Salvar correção'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
