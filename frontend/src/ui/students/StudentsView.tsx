import { useState } from 'react';
import { Plus, X } from 'lucide-react';
import type { PlatformController } from '@/application/usePlatformController';
import {
  CEFR_LEVELS,
  CEFR_META,
  CHANNEL_META,
  COMMON_TIMEZONES,
  GOAL_META,
  LEARNING_GOALS,
  LESSON_CHANNELS,
  STUDENT_STATUS_META,
} from '@/domain/badges';
import { getStudentRemainingCredits } from '@/domain/conflictEngine';
import type { CefrLevel, ContractType, LearningGoal, LessonChannel, Student, StudentStatus } from '@/domain/models';
import { formatCurrency } from '@/domain/timezone';
import { NewContractModal } from './NewContractModal';

export function StudentsView({ controller }: { controller: PlatformController }) {
  const { students, contracts, billingMonth, registerStudent, updateStudentStatus, createContract } = controller;
  const [search, setSearch] = useState('');
  const [showRegister, setShowRegister] = useState(false);
  const [contractModal, setContractModal] = useState<{
    student: Student;
    initialType: ContractType;
    initialCredits: number;
    initialUnitPrice: number;
  } | null>(null);

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [cefrLevel, setCefrLevel] = useState<CefrLevel>('B1');
  const [learningGoal, setLearningGoal] = useState<LearningGoal>('CONVERSATION');
  const [timezone, setTimezone] = useState('America/Sao_Paulo');
  const [preferredChannel, setPreferredChannel] = useState<LessonChannel>('MEET');

  const filtered = students.filter(
    (s) =>
      s.fullName.toLowerCase().includes(search.toLowerCase()) ||
      s.email.toLowerCase().includes(search.toLowerCase()),
  );

  const handleRegister = async (e: React.FormEvent) => {
    e.preventDefault();
    const created = await registerStudent({
      fullName,
      email,
      phone: phone || undefined,
      cefrLevel,
      learningGoal,
      timezone,
      preferredChannel,
    });
    if (created) {
      setFullName('');
      setEmail('');
      setPhone('');
      setShowRegister(false);
    }
  };

  return (
    <div className="stack-md">
      <div className="row-between">
        <input
          className="input"
          style={{ minWidth: 260 }}
          placeholder="Buscar por nome ou e-mail…"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <button type="button" className="btn btn-primary" onClick={() => setShowRegister(true)}>
          <Plus size={15} /> Novo aluno
        </button>
      </div>

      <section className="card table-wrap">
        <table className="table">
          <thead>
            <tr>
              <th>Aluno</th>
              <th>CEFR</th>
              <th>Objetivo</th>
              <th>Canal</th>
              <th>Fuso horário</th>
              <th>Saldo</th>
              <th>Status</th>
              <th>Ações</th>
            </tr>
          </thead>
          <tbody>
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={8} style={{ textAlign: 'center', padding: 28 }} className="muted">
                  {search.trim()
                    ? `Nenhum aluno encontrado para "${search.trim()}".`
                    : 'Nenhum aluno cadastrado ainda. Clique em "Novo aluno" para começar.'}
                </td>
              </tr>
            ) : (
              filtered.map((s) => {
                const creditInfo = getStudentRemainingCredits(s.id, contracts);
                const statusMeta = STUDENT_STATUS_META[s.status];
                const activeContracts = contracts.filter((c) => c.studentId === s.id && c.status === 'ACTIVE');
                const activeMonthly = activeContracts.find((c) => c.type === 'MONTHLY_FIXED');
                const activePackage = activeContracts.find((c) => c.type === 'CREDIT_PACKAGE');
                const unitPrice =
                  activePackage && activePackage.totalCredits > 0
                    ? Number((activePackage.priceAmount / activePackage.totalCredits).toFixed(2))
                    : 120;

                return (
                  <tr key={s.id}>
                    <td>
                      <div style={{ fontWeight: 600 }}>{s.fullName}</div>
                      <div className="muted">{s.email}</div>
                    </td>
                    <td><span className={CEFR_META[s.cefrLevel].className}>{s.cefrLevel}</span></td>
                    <td>{GOAL_META[s.learningGoal]}</td>
                    <td>{CHANNEL_META[s.preferredChannel]}</td>
                    <td className="muted">{s.timezone}</td>
                    <td>
                      {creditInfo.hasTrackedContract ? (
                        <div>
                          <strong>{creditInfo.remaining} cr.</strong>
                          {activePackage && (
                            <div className="muted" style={{ fontSize: 11.5 }}>
                              {formatCurrency(unitPrice, activePackage.currency)}/aula
                            </div>
                          )}
                        </div>
                      ) : activeMonthly ? (
                        <div>
                          <strong>Mensalidade</strong>
                          <div className="muted" style={{ fontSize: 11.5 }}>
                            {formatCurrency(activeMonthly.priceAmount, activeMonthly.currency)}/mês
                          </div>
                        </div>
                      ) : (
                        <span className="muted">Sem contrato ativo</span>
                      )}
                    </td>
                    <td><span className={statusMeta.className}>{statusMeta.label}</span></td>
                    <td>
                      <div className="toolbar-group" style={{ flexWrap: 'wrap' }}>
                        {s.status === 'ACTIVE' && (
                          <>
                            <button
                              type="button"
                              className="btn btn-sm"
                              onClick={() =>
                                setContractModal({
                                  student: s,
                                  initialType: 'CREDIT_PACKAGE',
                                  initialCredits: 1,
                                  initialUnitPrice: unitPrice,
                                })
                              }
                            >
                              +1 cr.
                            </button>
                            <button
                              type="button"
                              className="btn btn-sm"
                              onClick={() =>
                                setContractModal({
                                  student: s,
                                  initialType: 'CREDIT_PACKAGE',
                                  initialCredits: 4,
                                  initialUnitPrice: unitPrice,
                                })
                              }
                            >
                              +4 cr.
                            </button>
                            <button
                              type="button"
                              className="btn btn-sm"
                              onClick={() =>
                                setContractModal({
                                  student: s,
                                  initialType: activeMonthly ? 'MONTHLY_FIXED' : 'CREDIT_PACKAGE',
                                  initialCredits: 4,
                                  initialUnitPrice: unitPrice,
                                })
                              }
                            >
                              Contrato / Valor
                            </button>
                            <button
                              type="button"
                              className="btn btn-sm"
                              onClick={() => updateStudentStatus(s.id, 'PAUSED' as StudentStatus)}
                            >
                              Pausar
                            </button>
                          </>
                        )}
                        {s.status === 'PAUSED' && (
                          <button
                            type="button"
                            className="btn btn-sm"
                            onClick={() => updateStudentStatus(s.id, 'ACTIVE')}
                          >
                            Reativar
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

      {showRegister && (
        <div className="modal-backdrop" role="dialog" aria-modal="true">
          <form className="modal" onSubmit={handleRegister}>
            <div className="modal-header">
              <h2 style={{ fontFamily: 'var(--font-serif)', fontSize: 18 }}>Cadastrar aluno</h2>
              <button type="button" className="btn btn-icon" onClick={() => setShowRegister(false)} aria-label="Fechar">
                <X size={16} />
              </button>
            </div>
            <div className="modal-body">
              <div className="field">
                <label htmlFor="st-name">Nome completo</label>
                <input id="st-name" className="input" required value={fullName} onChange={(e) => setFullName(e.target.value)} />
              </div>
              <div className="form-grid">
                <div className="field">
                  <label htmlFor="st-email">E-mail</label>
                  <input id="st-email" type="email" className="input" required value={email} onChange={(e) => setEmail(e.target.value)} />
                </div>
                <div className="field">
                  <label htmlFor="st-phone">WhatsApp / Telefone</label>
                  <input id="st-phone" className="input" value={phone} onChange={(e) => setPhone(e.target.value)} />
                </div>
              </div>
              <div className="form-grid">
                <div className="field">
                  <label htmlFor="st-cefr">Nível CEFR</label>
                  <select id="st-cefr" className="select" value={cefrLevel} onChange={(e) => setCefrLevel(e.target.value as CefrLevel)}>
                    {CEFR_LEVELS.map((l) => <option key={l} value={l}>{l}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label htmlFor="st-goal">Objetivo</label>
                  <select id="st-goal" className="select" value={learningGoal} onChange={(e) => setLearningGoal(e.target.value as LearningGoal)}>
                    {LEARNING_GOALS.map((g) => <option key={g} value={g}>{GOAL_META[g]}</option>)}
                  </select>
                </div>
              </div>
              <div className="form-grid">
                <div className="field">
                  <label htmlFor="st-tz">Fuso horário</label>
                  <select id="st-tz" className="select" value={timezone} onChange={(e) => setTimezone(e.target.value)}>
                    {COMMON_TIMEZONES.map((tz) => <option key={tz} value={tz}>{tz}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label htmlFor="st-ch">Canal preferido</label>
                  <select id="st-ch" className="select" value={preferredChannel} onChange={(e) => setPreferredChannel(e.target.value as LessonChannel)}>
                    {LESSON_CHANNELS.map((c) => <option key={c} value={c}>{CHANNEL_META[c]}</option>)}
                  </select>
                </div>
              </div>
            </div>
            <div className="modal-footer">
              <button type="button" className="btn" onClick={() => setShowRegister(false)}>Cancelar</button>
              <button type="submit" className="btn btn-primary">Salvar aluno</button>
            </div>
          </form>
        </div>
      )}
      {contractModal && (
        <NewContractModal
          student={contractModal.student}
          initialType={contractModal.initialType}
          initialCredits={contractModal.initialCredits}
          initialUnitPrice={contractModal.initialUnitPrice}
          billingMonth={billingMonth}
          onCreate={createContract}
          onClose={() => setContractModal(null)}
        />
      )}
    </div>
  );
}
