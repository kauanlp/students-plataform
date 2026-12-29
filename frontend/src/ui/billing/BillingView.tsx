import type { PlatformController } from '@/application/usePlatformController';
import { INVOICE_STATUS_META } from '@/domain/badges';
import { formatCurrency } from '@/domain/timezone';

export function BillingView({ controller }: { controller: PlatformController }) {
  const { students, invoices, revenue, payInvoice, waiveInvoice, refundInvoice } = controller;
  const studentName = (id: string) => students.find((s) => s.id === id)?.fullName ?? 'Aluno';

  return (
    <div className="stack-md">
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
            {invoices.map((inv) => {
              const meta = INVOICE_STATUS_META[inv.status];
              return (
                <tr key={inv.id}>
                  <td>
                    <strong>{inv.description}</strong>
                    {inv.notes && <div className="muted">{inv.notes}</div>}
                  </td>
                  <td>{studentName(inv.studentId)}</td>
                  <td>{inv.dueDate}</td>
                  <td><strong>{formatCurrency(inv.amount, inv.currency)}</strong></td>
                  <td><span className={meta.className}>{meta.label}</span></td>
                  <td>
                    <div className="toolbar-group">
                      {(inv.status === 'PENDING' || inv.status === 'OVERDUE') && (
                        <>
                          <button
                            type="button"
                            className="btn btn-sm btn-primary"
                            onClick={() => payInvoice({ invoiceId: inv.id, notes: 'Baixa manual via painel' })}
                          >
                            Dar baixa
                          </button>
                          <button
                            type="button"
                            className="btn btn-sm"
                            onClick={() => waiveInvoice(inv.id, 'Isenção concedida pelo professor')}
                          >
                            Isentar
                          </button>
                        </>
                      )}
                      {inv.status === 'PAID' && (
                        <button
                          type="button"
                          className="btn btn-sm"
                          onClick={() => refundInvoice(inv.id, 'Estorno solicitado')}
                        >
                          Estornar
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </section>
    </div>
  );
}
