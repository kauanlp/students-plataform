import { useEffect, useState } from 'react';
import { BookOpen, ExternalLink } from 'lucide-react';
import type { PlatformController } from '@/application/usePlatformController';
import {
  CEFR_META,
  CHANNEL_META,
  HOMEWORK_STATUS_META,
  INVOICE_STATUS_META,
  MATERIAL_TYPE_META,
} from '@/domain/badges';
import type { StudentPortalView } from '@/domain/models';
import { formatCurrency, formatDateTimeInZone } from '@/domain/timezone';

export function PortalView({ controller }: { controller: PlatformController }) {
  const { students, getStudentPortal } = controller;
  const [selectedId, setSelectedId] = useState(students[0]?.id ?? '');
  const [portal, setPortal] = useState<StudentPortalView | null>(null);

  useEffect(() => {
    if (students.length === 0) {
      if (selectedId) setSelectedId('');
      setPortal(null);
      return;
    }
    if (!selectedId || !students.some((s) => s.id === selectedId)) {
      setSelectedId(students[0]!.id);
    }
  }, [students, selectedId]);

  useEffect(() => {
    if (!selectedId) {
      setPortal(null);
      return;
    }
    let cancelled = false;
    void getStudentPortal(selectedId)
      .then((res) => {
        if (!cancelled) setPortal(res);
      })
      .catch(() => {
        if (!cancelled) setPortal(null);
      });
    return () => {
      cancelled = true;
    };
  }, [selectedId, getStudentPortal]);

  return (
    <div className="stack-md">
      <div className="row-between">
        <p className="muted">Pré-visualização do portal no fuso horário individual do aluno.</p>
        <select
          className="select"
          aria-label="Visualizar portal do aluno"
          value={selectedId}
          onChange={(e) => setSelectedId(e.target.value)}
        >
          {students.map((s) => (
            <option key={s.id} value={s.id}>{s.fullName} ({s.timezone})</option>
          ))}
        </select>
      </div>

      {portal && (
        <>
          <div className="kpi-grid">
            <div className="card kpi-card">
              <span className="kpi-label">Nível atual</span>
              <span className="kpi-value">{portal.student.cefrLevel}</span>
              <span className="kpi-hint">Fuso: {portal.student.timezone}</span>
            </div>
            <div className="card kpi-card">
              <span className="kpi-label">Saldo de créditos</span>
              <span className="kpi-value">{portal.totalRemainingCredits}</span>
              <span className="kpi-hint">{portal.activeContracts.length} contrato(s) ativo(s)</span>
            </div>
            <div className="card kpi-card">
              <span className="kpi-label">Próximas aulas</span>
              <span className="kpi-value">{portal.upcomingLessons.length}</span>
              <span className="kpi-hint">Exibidas no seu fuso local</span>
            </div>
          </div>

          <section className="card card-padded stack-sm">
            <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 18 }}>Próximas aulas</h2>
            {portal.upcomingLessons.length === 0 ? (
              <p className="muted">Nenhuma aula agendada no momento.</p>
            ) : (
              portal.upcomingLessons.map((l) => (
                <div key={l.id} className="row-between card card-padded" style={{ background: 'var(--bg-canvas)' }}>
                  <div>
                    <strong>{formatDateTimeInZone(l.scheduledStartUtc, portal.student.timezone)}</strong>
                    <div className="muted">{CHANNEL_META[l.channel]}</div>
                  </div>
                  {l.meetingUrl && (
                    <a href={l.meetingUrl} target="_blank" rel="noreferrer" className="btn btn-sm btn-primary" style={{ textDecoration: 'none' }}>
                      Entrar <ExternalLink size={12} />
                    </a>
                  )}
                </div>
              ))
            )}
          </section>

          <div className="form-grid">
            <section className="card card-padded stack-sm">
              <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 18 }}>Materiais recomendados</h2>
              {portal.materials.map((m) => (
                <div key={m.id} className="row-between">
                  <div>
                    <div style={{ fontWeight: 600, fontSize: 13 }}>{m.title}</div>
                    <span className={CEFR_META[m.cefrLevel].className}>{m.cefrLevel}</span>{' '}
                    <span className="muted">{MATERIAL_TYPE_META[m.type]}</span>
                  </div>
                  <a href={m.resourceUrl} target="_blank" rel="noreferrer" className="btn btn-sm" style={{ textDecoration: 'none' }}>
                    <BookOpen size={13} /> Abrir
                  </a>
                </div>
              ))}
            </section>

            <section className="card card-padded stack-sm">
              <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 18 }}>Tarefas & Financeiro</h2>
              {portal.assignments.map((hw) => (
                <div key={hw.id} className="row-between">
                  <span style={{ fontSize: 13 }}>{hw.title}</span>
                  <span className={HOMEWORK_STATUS_META[hw.status].className}>{HOMEWORK_STATUS_META[hw.status].label}</span>
                </div>
              ))}
              <hr className="divider" />
              {portal.financialHistory.map((inv) => (
                <div key={inv.id} className="row-between">
                  <span style={{ fontSize: 13 }}>{inv.description} · {formatCurrency(inv.amount, inv.currency)}</span>
                  <span className={INVOICE_STATUS_META[inv.status].className}>{INVOICE_STATUS_META[inv.status].label}</span>
                </div>
              ))}
            </section>
          </div>
        </>
      )}
    </div>
  );
}
