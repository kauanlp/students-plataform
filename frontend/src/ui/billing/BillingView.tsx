import { useEffect, useState } from 'react';
import { ExternalLink, Plus, Upload, X } from 'lucide-react';
import type { PlatformController } from '@/application/usePlatformController';
import { INVOICE_STATUS_META } from '@/domain/badges';
import type { Invoice, InvoiceStatus } from '@/domain/models';
import { formatCurrency, formatLocalDateBr } from '@/domain/timezone';

const INVOICE_STATUSES: InvoiceStatus[] = ['PENDING', 'PAID', 'OVERDUE', 'WAIVED', 'REFUNDED'];

export function BillingView({ controller }: { controller: PlatformController }) {
  const {
    students,
    contracts,
    invoices,
    revenue,
    billingMonth,
    loadInvoices,
    generateInvoice,
    payInvoice,
    waiveInvoice,
    refundInvoice,
    uploadFile,
  } = controller;

  const [monthFilter, setMonthFilter] = useState<string>(billingMonth);
  const [statusFilter, setStatusFilter] = useState<InvoiceStatus | ''>('');
  const [studentFilter, setStudentFilter] = useState<string>('');

  // Nova cobrança modal
  const [showNewInvoice, setShowNewInvoice] = useState(false);
  const [newContractId, setNewContractId] = useState('');
  const [newRefMonth, setNewRefMonth] = useState(billingMonth);
  const [newDueDate, setNewDueDate] = useState('');
  const [newDescription, setNewDescription] = useState('');

  // Action modal (Dar baixa / Isentar / Estornar)
  const [actionModal, setActionModal] = useState<{
    mode: 'pay' | 'waive' | 'refund';
    invoice: Invoice;
  } | null>(null);
  const [proofUrl, setProofUrl] = useState('');
  const [actionNotes, setActionNotes] = useState('');
  const [uploadingProof, setUploadingProof] = useState(false);

  useEffect(() => {
    setMonthFilter(billingMonth);
  }, [billingMonth]);

  const applyFilters = (next: { month?: string; status?: InvoiceStatus | ''; studentId?: string }) => {
    const m = next.month ?? monthFilter;
    const st = next.status !== undefined ? next.status : statusFilter;
    const sid = next.studentId !== undefined ? next.studentId : studentFilter;
    void loadInvoices({
      month: m || undefined,
      status: st || undefined,
      studentId: sid || undefined,
    });
  };

  const studentName = (id: string) => students.find((s) => s.id === id)?.fullName ?? 'Aluno';

  const openNewInvoice = () => {
    const first = contracts[0];
    setNewContractId(first?.id ?? '');
    setNewRefMonth(monthFilter || billingMonth);
    setNewDueDate(monthFilter ? `${monthFilter}-10` : '');
    setNewDescription('');
    setShowNewInvoice(true);
  };

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!newContractId || !newRefMonth) return;
    const created = await generateInvoice({
      contractId: newContractId,
      referenceMonth: newRefMonth,
      customDueDate: newDueDate || undefined,
      customDescription: newDescription.trim() || undefined,
    });
    if (created) {
      setShowNewInvoice(false);
    }
  };

  const handleActionConfirm = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!actionModal) return;
    if (actionModal.mode === 'pay') {
      await payInvoice({
        invoiceId: actionModal.invoice.id,
        paymentProofUrl: proofUrl.trim() || undefined,
        notes: actionNotes.trim() || undefined,
      });
    } else if (actionModal.mode === 'waive') {
      if (!actionNotes.trim()) return;
      await waiveInvoice(actionModal.invoice.id, actionNotes.trim());
    } else {
      if (!actionNotes.trim()) return;
      await refundInvoice(actionModal.invoice.id, actionNotes.trim());
    }
    setActionModal(null);
    setProofUrl('');
    setActionNotes('');
  };

  return (
    <div className="stack-md">
      {/* Filtros dinâmicos (QA-05) */}
      <div className="calendar-toolbar">
        <div className="toolbar-group" style={{ flexWrap: 'wrap' }}>
          <input
            type="month"
            className="input"
            aria-label="Filtrar por mês"
            value={monthFilter}
            onChange={(e) => {
              setMonthFilter(e.target.value);
              applyFilters({ month: e.target.value });
            }}
          />
          <select
            className="select"
            aria-label="Filtrar por status"
            value={statusFilter}
            onChange={(e) => {
              const val = e.target.value as InvoiceStatus | '';
              setStatusFilter(val);
              applyFilters({ status: val });
            }}
          >
            <option value="">Todos os status</option>
            {INVOICE_STATUSES.map((st) => (
              <option key={st} value={st}>{INVOICE_STATUS_META[st].label}</option>
            ))}
          </select>
          <select
            className="select"
            aria-label="Filtrar por aluno"
            value={studentFilter}
            onChange={(e) => {
              setStudentFilter(e.target.value);
              applyFilters({ studentId: e.target.value });
            }}
          >
            <option value="">Todos os alunos</option>
            {students.map((s) => (
              <option key={s.id} value={s.id}>{s.fullName}</option>
            ))}
          </select>
        </div>
        <button
          type="button"
          className="btn btn-primary"
          onClick={openNewInvoice}
          disabled={contracts.length === 0}
        >
          <Plus size={15} /> Nova cobrança
        </button>
      </div>

      {revenue && (
        <div className="kpi-grid">
          <div className="card kpi-card">
            <span className="kpi-label">Faturado ({revenue.yearMonth})</span>
            <span className="kpi-value">{formatCurrency(revenue.totalBilled, revenue.currency)}</span>
            <span className="kpi-hint">Recebido + pendente + atrasado</span>
          </div>
          <div className="card kpi-card">
            <span className="kpi-label">Recebido</span>
            <span className="kpi-value">{formatCurrency(revenue.totalPaid, revenue.currency)}</span>
            <span className="kpi-hint">Confirmado no período</span>
          </div>
          <div className="card kpi-card">
            <span className="kpi-label">Inadimplência</span>
            <span className="kpi-value">{revenue.delinquencyRatePercent.toFixed(1)}%</span>
            <span className="kpi-hint">{revenue.overdueCount} fatura(s) atrasada(s)</span>
          </div>
          <div className="card kpi-card">
            <span className="kpi-label">Em aberto (atraso)</span>
            <span className="kpi-value">{formatCurrency(revenue.totalOverdue, revenue.currency)}</span>
            <span className="kpi-hint">Pendente: {formatCurrency(revenue.totalPending, revenue.currency)}</span>
          </div>
        </div>
      )}

      <section className="card table-wrap">
        <div style={{ padding: '14px 18px', borderBottom: '1px solid var(--border-subtle)' }}>
          <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 19 }}>Faturas e Cobranças</h2>
        </div>
        <table className="table">
          <thead>
            <tr>
              <th>Descrição</th>
              <th>Aluno</th>
              <th>Vencimento</th>
              <th>Valor</th>
              <th>Status</th>
              <th>Ações</th>
            </tr>
          </thead>
          <tbody>
            {invoices.length === 0 ? (
              <tr>
                <td colSpan={6} style={{ textAlign: 'center', padding: 28 }} className="muted">
                  Nenhuma fatura encontrada para os filtros selecionados.
                </td>
              </tr>
            ) : (
              invoices.map((inv) => {
                const meta = INVOICE_STATUS_META[inv.status];
                return (
                  <tr key={inv.id}>
                    <td>
                      <strong>{inv.description}</strong>
                      {inv.notes && <div className="muted">{inv.notes}</div>}
                      {inv.paymentProofUrl && (
                        <a
                          href={inv.paymentProofUrl}
                          target="_blank"
                          rel="noreferrer"
                          className="muted"
                          style={{ fontSize: 12, display: 'inline-flex', alignItems: 'center', gap: 4, marginTop: 2 }}
                        >
                          Comprovante <ExternalLink size={11} />
                        </a>
                      )}
                    </td>
                    <td>{studentName(inv.studentId)}</td>
                    <td>{formatLocalDateBr(inv.dueDate)}</td>
                    <td><strong>{formatCurrency(inv.amount, inv.currency)}</strong></td>
                    <td><span className={meta.className}>{meta.label}</span></td>
                    <td>
                      <div className="toolbar-group">
                        {(inv.status === 'PENDING' || inv.status === 'OVERDUE') && (
                          <>
                            <button
                              type="button"
                              className="btn btn-sm btn-primary"
                              onClick={() => {
                                setActionModal({ mode: 'pay', invoice: inv });
                                setProofUrl('');
                                setActionNotes('');
                              }}
                            >
                              Dar baixa
                            </button>
                            <button
                              type="button"
                              className="btn btn-sm"
                              onClick={() => {
                                setActionModal({ mode: 'waive', invoice: inv });
                                setActionNotes('');
                              }}
                            >
                              Isentar
                            </button>
                          </>
                        )}
                        {inv.status === 'PAID' && (
                          <button
                            type="button"
                            className="btn btn-sm"
                            onClick={() => {
                              setActionModal({ mode: 'refund', invoice: inv });
                              setActionNotes('');
                            }}
                          >
                            Estornar
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </section>

      {/* Modal: Nova cobrança */}
      {showNewInvoice && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="new-inv-title">
          <form className="modal" onSubmit={handleGenerate}>
            <div className="modal-header">
              <h2 id="new-inv-title" style={{ fontFamily: 'var(--font-serif)', fontSize: 18 }}>Nova cobrança</h2>
              <button type="button" className="btn btn-icon" onClick={() => setShowNewInvoice(false)} aria-label="Fechar">
                <X size={16} />
              </button>
            </div>
            <div className="modal-body">
              <div className="field">
                <label htmlFor="inv-contract">Aluno / Contrato</label>
                <select
                  id="inv-contract"
                  className="select"
                  required
                  value={newContractId}
                  onChange={(e) => setNewContractId(e.target.value)}
                >
                  {contracts.map((c) => (
                    <option key={c.id} value={c.id}>
                      {studentName(c.studentId)} — {c.type === 'MONTHLY_FIXED' ? 'Mensalidade' : `${c.totalCredits} cr.`} ({formatCurrency(c.priceAmount, c.currency)})
                    </option>
                  ))}
                </select>
              </div>
              <div className="form-grid">
                <div className="field">
                  <label htmlFor="inv-ref-month">Mês de referência</label>
                  <input
                    id="inv-ref-month"
                    type="month"
                    className="input"
                    required
                    value={newRefMonth}
                    onChange={(e) => setNewRefMonth(e.target.value)}
                  />
                </div>
                <div className="field">
                  <label htmlFor="inv-due">Vencimento (opcional)</label>
                  <input
                    id="inv-due"
                    type="date"
                    className="input"
                    value={newDueDate}
                    onChange={(e) => setNewDueDate(e.target.value)}
                  />
                </div>
              </div>
              <div className="field">
                <label htmlFor="inv-desc">Descrição (opcional)</label>
                <input
                  id="inv-desc"
                  className="input"
                  placeholder="Ex.: Mensalidade ou Pacote de 4 aulas"
                  value={newDescription}
                  onChange={(e) => setNewDescription(e.target.value)}
                />
              </div>
            </div>
            <div className="modal-footer">
              <button type="button" className="btn" onClick={() => setShowNewInvoice(false)}>Cancelar</button>
              <button type="submit" className="btn btn-primary">Gerar cobrança</button>
            </div>
          </form>
        </div>
      )}

      {/* Modal: Dar baixa / Isentar / Estornar */}
      {actionModal && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="inv-action-title">
          <form className="modal" onSubmit={handleActionConfirm}>
            <div className="modal-header">
              <h2 id="inv-action-title" style={{ fontFamily: 'var(--font-serif)', fontSize: 18 }}>
                {actionModal.mode === 'pay'
                  ? 'Dar baixa em fatura'
                  : actionModal.mode === 'waive'
                    ? 'Isentar fatura'
                    : 'Estornar fatura'}
              </h2>
              <button type="button" className="btn btn-icon" onClick={() => setActionModal(null)} aria-label="Fechar">
                <X size={16} />
              </button>
            </div>
            <div className="modal-body">
              <p className="muted" style={{ fontSize: 13 }}>
                {actionModal.invoice.description} ·{' '}
                <strong>{formatCurrency(actionModal.invoice.amount, actionModal.invoice.currency)}</strong>
              </p>
              {actionModal.mode === 'pay' && (
                <div className="field">
                  <div className="row-between">
                    <label htmlFor="inv-proof">Comprovante (URL ou upload S3)</label>
                    <label className="btn btn-sm" style={{ cursor: uploadingProof ? 'wait' : 'pointer' }}>
                      <Upload size={13} /> {uploadingProof ? 'Enviando ao S3…' : 'Anexar no S3'}
                      <input
                        type="file"
                        accept=".pdf,image/*"
                        style={{ display: 'none' }}
                        disabled={uploadingProof}
                        onChange={async (e) => {
                          const file = e.target.files?.[0];
                          e.target.value = '';
                          if (!file) return;
                          setUploadingProof(true);
                          const uploaded = await uploadFile('PAYMENT_PROOFS', file);
                          setUploadingProof(false);
                          if (uploaded) {
                            setProofUrl(uploaded.resourceUrl);
                          }
                        }}
                      />
                    </label>
                  </div>
                  <input
                    id="inv-proof"
                    className="input"
                    placeholder="https://... ou anexe PDF/imagem no S3"
                    value={proofUrl}
                    onChange={(e) => setProofUrl(e.target.value)}
                  />
                </div>
              )}
              <div className="field">
                <label htmlFor="inv-notes">
                  {actionModal.mode === 'pay' ? 'Observações (opcional)' : 'Motivo obrigatório'}
                </label>
                <textarea
                  id="inv-notes"
                  className="input"
                  rows={3}
                  required={actionModal.mode !== 'pay'}
                  placeholder={
                    actionModal.mode === 'pay'
                      ? 'Ex.: Pago via PIX'
                      : 'Descreva o motivo desta operação'
                  }
                  value={actionNotes}
                  onChange={(e) => setActionNotes(e.target.value)}
                />
              </div>
            </div>
            <div className="modal-footer">
              <button type="button" className="btn" onClick={() => setActionModal(null)}>Cancelar</button>
              <button type="submit" className="btn btn-primary">
                {actionModal.mode === 'pay'
                  ? 'Confirmar baixa'
                  : actionModal.mode === 'waive'
                    ? 'Confirmar isenção'
                    : 'Confirmar estorno'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
