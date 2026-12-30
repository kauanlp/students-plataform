import { useState } from 'react';
import {
  BookOpen,
  CalendarDays,
  CreditCard,
  GraduationCap,
  Users,
  X,
} from 'lucide-react';
import { usePlatformController } from '@/application/usePlatformController';
import type { NavSection } from '@/domain/models';
import { BillingView } from '@/ui/billing/BillingView';
import { CalendarView } from '@/ui/calendar/CalendarView';
import { CurriculumView } from '@/ui/curriculum/CurriculumView';
import { PortalView } from '@/ui/portal/PortalView';
import { StudentsView } from '@/ui/students/StudentsView';

const NAV_ITEMS: { id: NavSection; label: string; subtitle: string; icon: typeof CalendarDays }[] = [
  { id: 'calendar', label: 'Agenda', subtitle: 'Arraste aulas para reagendar com prévia de conflito em tempo real', icon: CalendarDays },
  { id: 'students', label: 'Alunos', subtitle: 'Cadastro, nível CEFR, fuso horário e saldo de pacotes', icon: Users },
  { id: 'curriculum', label: 'Currículo', subtitle: 'Materiais reutilizáveis, lições de casa e evolução por habilidade', icon: BookOpen },
  { id: 'billing', label: 'Financeiro', subtitle: 'Receita mensal, inadimplência, baixas e estornos', icon: CreditCard },
  { id: 'portal', label: 'Portal do Aluno', subtitle: 'Visão simplificada do aluno no próprio fuso horário', icon: GraduationCap },
];

export function App() {
  const controller = usePlatformController('America/Sao_Paulo');
  const [section, setSection] = useState<NavSection>('calendar');
  const activeMeta = NAV_ITEMS.find((i) => i.id === section) ?? NAV_ITEMS[0]!;

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="sidebar-header-row">
          <div className="brand">
            <div className="brand-mark">M</div>
            <div>
              <div className="brand-title">My English Studio</div>
              <div className="brand-subtitle">Gestão de Alunos</div>
            </div>
          </div>

          <button
            type="button"
            className="btn btn-sm mobile-mode-toggle"
            onClick={() => controller.setApiMode((m) => (m === 'demo' ? 'http' : 'demo'))}
            aria-label="Alternar fonte de dados"
          >
            <span className={`badge ${controller.apiMode === 'http' ? 'badge-scheduled' : 'badge-warning'}`}>
              {controller.apiMode === 'http' ? 'API Live' : 'Demo'}
            </span>
          </button>
        </div>

        <nav className="nav-list" aria-label="Navegação principal">
          {NAV_ITEMS.map((item) => {
            const Icon = item.icon;
            return (
              <button
                key={item.id}
                type="button"
                className={`nav-item ${section === item.id ? 'active' : ''}`}
                onClick={() => setSection(item.id)}
              >
                <Icon size={18} />
                <span>{item.id === 'portal' ? 'Portal' : item.label}</span>
              </button>
            );
          })}
        </nav>

        <div className="sidebar-footer">
          <div className="row-between">
            <span className="muted" style={{ fontWeight: 600 }}>Fonte de dados</span>
            <span className={`badge ${controller.apiMode === 'http' ? 'badge-scheduled' : 'badge-warning'}`}>
              {controller.apiMode === 'http' ? 'API Live' : 'Modo Demo'}
            </span>
          </div>
          <button
            type="button"
            className="btn btn-sm"
            onClick={() => controller.setApiMode((m) => (m === 'demo' ? 'http' : 'demo'))}
          >
            Alternar para {controller.apiMode === 'demo' ? 'API Quarkus' : 'Modo Demo'}
          </button>
          <span className="muted">Fuso: {controller.teacherTimeZone}</span>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div className="topbar-title">
            <h1>{activeMeta.label}</h1>
            <p className="topbar-subtitle">{activeMeta.subtitle}</p>
          </div>
        </header>

        <main className="page-content">
          {section === 'calendar' && <CalendarView controller={controller} />}
          {section === 'students' && <StudentsView controller={controller} />}
          {section === 'curriculum' && <CurriculumView controller={controller} />}
          {section === 'billing' && <BillingView controller={controller} />}
          {section === 'portal' && <PortalView controller={controller} />}
        </main>
      </div>

      {/* Toasts */}
      <div className="toast-stack" aria-live="polite">
        {controller.toasts.map((toast) => (
          <div key={toast.id} className={`toast ${toast.kind}`}>
            <div>
              <strong>{toast.title}</strong>
              {toast.detail && <div style={{ fontSize: 12, marginTop: 2 }}>{toast.detail}</div>}
            </div>
            <button
              type="button"
              className="btn btn-icon"
              style={{ border: 'none', background: 'transparent', padding: 2 }}
              onClick={() => controller.dismissToast(toast.id)}
              aria-label="Fechar aviso"
            >
              <X size={14} />
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}
