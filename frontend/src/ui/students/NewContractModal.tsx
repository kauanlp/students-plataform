import { useState } from 'react';
import { X } from 'lucide-react';
import type { ContractType, Student } from '@/domain/models';
import { formatCurrency } from '@/domain/timezone';
import type { CreateContractInput } from '@/infrastructure/apiPort';

interface NewContractModalProps {
  student: Student;
  initialType?: ContractType;
  initialCredits?: number;
  initialUnitPrice?: number;
  billingMonth: string;
  onCreate: (
    studentId: string,
    input: CreateContractInput,
    options: { generateInvoiceNow: boolean; referenceMonth: string; customDescription?: string },
  ) => Promise<unknown>;
  onClose: () => void;
}

export function calculatePackageTotal(unitPrice: number, credits: number): number {
  if (!Number.isFinite(unitPrice) || !Number.isFinite(credits) || unitPrice < 0 || credits < 0) {
    return 0;
  }
  return Number((unitPrice * credits).toFixed(2));
}

export function NewContractModal({
  student,
  initialType = 'CREDIT_PACKAGE',
  initialCredits = 4,
  initialUnitPrice = 120,
  billingMonth,
  onCreate,
  onClose,
}: NewContractModalProps) {
  const [type, setType] = useState<ContractType>(initialType);
  const [credits, setCredits] = useState<number>(initialCredits);
  const [unitPrice, setUnitPrice] = useState<string>(initialType === 'MAKEUP_CREDIT' ? '0' : String(initialUnitPrice));
  const [totalPrice, setTotalPrice] = useState<string>(
    initialType === 'MAKEUP_CREDIT'
      ? '0'
      : String(calculatePackageTotal(initialUnitPrice, initialCredits)),
  );
  const [billingDayOfMonth, setBillingDayOfMonth] = useState<number>(10);
  const [referenceMonth, setReferenceMonth] = useState<string>(billingMonth);
  const [generateInvoiceNow, setGenerateInvoiceNow] = useState<boolean>(initialType !== 'MAKEUP_CREDIT');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const selectQuickCredits = (qty: number) => {
    setCredits(qty);
    if (type === 'CREDIT_PACKAGE') {
      const parsedUnit = Number(unitPrice);
      if (Number.isFinite(parsedUnit) && parsedUnit >= 0) {
        setTotalPrice(String(calculatePackageTotal(parsedUnit, qty)));
      }
    }
  };

  const handleUnitPriceChange = (raw: string) => {
    setUnitPrice(raw);
    const parsed = Number(raw);
    if (type === 'CREDIT_PACKAGE' && Number.isFinite(parsed) && parsed >= 0) {
      setTotalPrice(String(calculatePackageTotal(parsed, credits)));
    }
  };

  const handleTotalPriceChange = (raw: string) => {
    setTotalPrice(raw);
    const parsedTotal = Number(raw);
    if (type === 'CREDIT_PACKAGE' && credits > 0 && Number.isFinite(parsedTotal) && parsedTotal >= 0) {
      setUnitPrice(String(Number((parsedTotal / credits).toFixed(2))));
    }
  };

  const handleTypeChange = (nextType: ContractType) => {
    setType(nextType);
    if (nextType === 'MAKEUP_CREDIT') {
      setTotalPrice('0');
      setUnitPrice('0');
      setGenerateInvoiceNow(false);
    } else if (nextType === 'MONTHLY_FIXED') {
      setGenerateInvoiceNow(true);
      if (Number(totalPrice) <= 0) setTotalPrice('680');
    } else {
      setGenerateInvoiceNow(true);
      const parsedUnit = Number(unitPrice) > 0 ? Number(unitPrice) : 120;
      setUnitPrice(String(parsedUnit));
      setTotalPrice(String(calculatePackageTotal(parsedUnit, credits || 4)));
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    const parsedTotal = Number(totalPrice);
    if (!Number.isFinite(parsedTotal) || parsedTotal < 0) {
      setError('Informe um valor total válido.');
      return;
    }
    if (type !== 'MAKEUP_CREDIT' && generateInvoiceNow && parsedTotal <= 0) {
      setError('Para gerar fatura automaticamente, informe um valor maior que zero.');
      return;
    }
    if (type === 'CREDIT_PACKAGE' && credits < 1) {
      setError('Informe ao menos 1 crédito.');
      return;
    }
    if (type === 'MONTHLY_FIXED' && (billingDayOfMonth < 1 || billingDayOfMonth > 28)) {
      setError('O dia de vencimento deve estar entre 1 e 28.');
      return;
    }

    const description =
      type === 'CREDIT_PACKAGE'
        ? `Pacote ${credits} aula(s) — ${student.fullName}`
        : type === 'MONTHLY_FIXED'
          ? `Mensalidade (${referenceMonth}) — ${student.fullName}`
          : `Reposição ${credits} crédito(s) — ${student.fullName}`;

    setSubmitting(true);
    const created = await onCreate(
      student.id,
      {
        type,
        totalCredits: type === 'MONTHLY_FIXED' ? undefined : credits,
        priceAmount: parsedTotal,
        currency: 'BRL',
        billingDayOfMonth: type === 'MONTHLY_FIXED' ? billingDayOfMonth : undefined,
      },
      {
        generateInvoiceNow: type !== 'MAKEUP_CREDIT' && generateInvoiceNow,
        referenceMonth,
        customDescription: description,
      },
    );
    setSubmitting(false);
    if (created) onClose();
  };

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="new-contract-title">
      <form className="modal" onSubmit={handleSubmit}>
        <div className="modal-header">
          <div>
            <h2 id="new-contract-title" style={{ fontFamily: 'var(--font-serif)', fontSize: 18 }}>
              Contrato &amp; Valor
            </h2>
            <p className="muted" style={{ fontSize: 12.5 }}>{student.fullName}</p>
          </div>
          <button type="button" className="btn btn-icon" onClick={onClose} aria-label="Fechar">
            <X size={16} />
          </button>
        </div>

        <div className="modal-body">
          <div className="field">
            <label htmlFor="ct-type">Tipo de contrato</label>
            <select
              id="ct-type"
              className="select"
              value={type}
              onChange={(e) => handleTypeChange(e.target.value as ContractType)}
            >
              <option value="CREDIT_PACKAGE">Pacote de créditos / Aula avulsa</option>
              <option value="MONTHLY_FIXED">Mensalidade fixa</option>
              <option value="MAKEUP_CREDIT">Crédito de reposição</option>
            </select>
          </div>

          {(type === 'CREDIT_PACKAGE' || type === 'MAKEUP_CREDIT') && (
            <div className="field">
              <label>Quantidade de créditos</label>
              <div className="toolbar-group" style={{ flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className={`btn btn-sm ${credits === 1 ? 'btn-primary' : ''}`}
                  onClick={() => selectQuickCredits(1)}
                >
                  1 crédito (aula avulsa)
                </button>
                <button
                  type="button"
                  className={`btn btn-sm ${credits === 4 ? 'btn-primary' : ''}`}
                  onClick={() => selectQuickCredits(4)}
                >
                  4 créditos
                </button>
                <input
                  type="number"
                  min={1}
                  max={100}
                  className="input"
                  style={{ width: 90 }}
                  aria-label="Quantidade de créditos"
                  value={credits}
                  onChange={(e) => selectQuickCredits(Math.max(1, Number(e.target.value) || 1))}
                />
              </div>
            </div>
          )}

          {type === 'CREDIT_PACKAGE' && (
            <div className="form-grid">
              <div className="field">
                <label htmlFor="ct-unit-price">Valor por aula (BRL)</label>
                <input
                  id="ct-unit-price"
                  type="number"
                  step="0.01"
                  min="0"
                  className="input"
                  value={unitPrice}
                  onChange={(e) => handleUnitPriceChange(e.target.value)}
                />
              </div>
              <div className="field">
                <label htmlFor="ct-total-price">Valor total do pacote (BRL)</label>
                <input
                  id="ct-total-price"
                  type="number"
                  step="0.01"
                  min="0"
                  className="input"
                  value={totalPrice}
                  onChange={(e) => handleTotalPriceChange(e.target.value)}
                  required
                />
              </div>
            </div>
          )}

          {type === 'MONTHLY_FIXED' && (
            <div className="form-grid">
              <div className="field">
                <label htmlFor="ct-monthly-price">Valor mensal (BRL)</label>
                <input
                  id="ct-monthly-price"
                  type="number"
                  step="0.01"
                  min="0"
                  className="input"
                  value={totalPrice}
                  onChange={(e) => setTotalPrice(e.target.value)}
                  required
                />
              </div>
              <div className="field">
                <label htmlFor="ct-billing-day">Dia de vencimento (1–28)</label>
                <input
                  id="ct-billing-day"
                  type="number"
                  min={1}
                  max={28}
                  className="input"
                  value={billingDayOfMonth}
                  onChange={(e) => setBillingDayOfMonth(Math.min(28, Math.max(1, Number(e.target.value) || 1)))}
                  required
                />
              </div>
            </div>
          )}

          {type !== 'MAKEUP_CREDIT' && (
            <div className="stack-sm" style={{ background: 'var(--bg-canvas)', padding: 12, borderRadius: 8 }}>
              <label style={{ display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer', fontSize: 13.5 }}>
                <input
                  type="checkbox"
                  checked={generateInvoiceNow}
                  onChange={(e) => setGenerateInvoiceNow(e.target.checked)}
                />
                <span>Gerar fatura no Financeiro automaticamente</span>
              </label>
              {generateInvoiceNow && (
                <div className="field">
                  <label htmlFor="ct-ref-month">Mês de referência</label>
                  <input
                    id="ct-ref-month"
                    type="month"
                    className="input"
                    value={referenceMonth}
                    onChange={(e) => setReferenceMonth(e.target.value)}
                  />
                </div>
              )}
              <span className="muted" style={{ fontSize: 12.5 }}>
                Total previsto: <strong>{formatCurrency(Number(totalPrice) || 0, 'BRL')}</strong>
              </span>
            </div>
          )}

          {error && <div className="alert alert-danger">{error}</div>}
        </div>

        <div className="modal-footer">
          <button type="button" className="btn" onClick={onClose}>Cancelar</button>
          <button type="submit" className="btn btn-primary" disabled={submitting}>
            {submitting ? 'Salvando...' : 'Salvar contrato'}
          </button>
        </div>
      </form>
    </div>
  );
}
