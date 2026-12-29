# English Teacher Student Management Platform

Plataforma backend em **Kotlin (JVM 21)** + **Quarkus 3.15 LTS** + **PostgreSQL / Flyway** para gestão operacional, pedagógica e financeira de um professor independente de inglês (alunos individuais e turmas reduzidas).

## Arquitetura Limpa / Hexagonal

```text
src/main/kotlin/com/englishplatform/
├── domain/                       # Kotlin puro (ZERO Quarkus/JPA/HTTP)
│   ├── shared/                   # Money, TimeInterval, DateTimeConverter, DomainError, DomainResult, DomainEvent, Ports
│   ├── student/                  # Student, ClassGroup, EnrollmentContract, ContractFactory, State Machines, Ports
│   ├── scheduling/               # LessonSession, LessonSessionFactory, CancellationPolicy (Strategy), SchedulingValidationChain (CoR)
│   ├── curriculum/               # StudyTrack, Material, LessonAssignment (Homework State Machine), Ports
│   ├── assessment/               # SkillAssessment, SkillScore, StudentProgressTimeline, Ports
│   ├── billing/                  # Invoice, BillingCalculationStrategy, InvoiceFactory, CreditLedgerEntry, IdempotencyRecord, MonthlyRevenueSummary
│   ├── audit/                    # AuditAction, AuditLogEntry, AuditLogRepository
│   └── notification/             # NotificationMessage, ChannelNotificationAdapter, NotificationGateway
├── application/                  # Casos de uso puros + handlers de eventos (sem HTTP/JPA)
│   ├── student/                  # Cadastro, status, observações, turmas reduzidas e contratos
│   ├── scheduling/               # Agendamento pontual/recorrente, reagendamento, cancelamento, presença/resumo
│   ├── curriculum/               # Trilhas CEFR, materiais reutilizáveis e fluxo de lição de casa
│   ├── assessment/               # Rubricas por habilidade e linha do tempo de evolução
│   ├── billing/                  # Faturamento, baixa manual/webhook idempotente, estorno, ajuste de créditos, receita mensal
│   ├── portal/                   # Visão consolidada do portal do aluno e consulta de auditoria
│   └── events/                   # AuditTrailEventHandler e NotificationEventHandler
├── adapters/web/                 # Borda REST (Jakarta RS, Bean Validation, DTOs, mappers e ApiErrorHandling centralizado)
└── infrastructure/               # Quarkus CDI, @ConfigMapping, Flyway (V1–V5), entidades JPA, Panache DAOs, adapters externos
```

## Principais Endpoints REST

- **Alunos & Turmas:** `POST/GET /api/v1/students`, `GET /api/v1/students/{id}`, `PATCH /api/v1/students/{id}/status`, `POST /api/v1/students/{id}/notes`, `POST/GET /api/v1/students/{id}/contracts`, `POST /api/v1/class-groups`
- **Agenda & Aulas:** `POST /api/v1/lessons`, `POST /api/v1/lessons/recurring`, `POST /api/v1/lessons/{id}/reschedule`, `POST /api/v1/lessons/{id}/cancel`, `POST /api/v1/lessons/{id}/attendance`, `GET /api/v1/lessons`
- **Currículo & Avaliações:** `POST/GET /api/v1/curriculum/tracks`, `POST/GET /api/v1/curriculum/materials`, `POST /api/v1/curriculum/assignments`, `POST /api/v1/curriculum/assignments/{id}/submit`, `POST /api/v1/curriculum/assignments/{id}/review`, `POST /api/v1/assessments`, `GET /api/v1/assessments/students/{studentId}/timeline`
- **Financeiro & Webhooks:** `POST /api/v1/billing/invoices`, `POST /api/v1/billing/invoices/{id}/pay`, `POST /api/v1/billing/invoices/{id}/waive`, `POST /api/v1/billing/invoices/{id}/refund`, `POST /api/v1/billing/contracts/{contractId}/credits/adjust`, `GET /api/v1/billing/reports/monthly`, `GET /api/v1/billing/students/{studentId}/ledger`, `POST /api/v1/webhooks/payments`
- **Portal do Aluno & Auditoria:** `GET /api/v1/portal/students/{studentId}`, `GET /api/v1/audit/logs`, `GET /api/v1/audit/logs/entities/{entityId}`

## Execução Local e Testes

```bash
# 1. Variáveis de ambiente (nunca commitar segredos)
cp .env.example .env

# 2. Testes unitários puros (JUnit 5 + MockK) — sem dependência de banco/Quarkus
./mvnw test

# 3. Suite completa: unitários + @QuarkusTest contra PostgreSQL real (Flyway V1–V5 + Hibernate validate)
./mvnw verify

# 4. Rodar com PostgreSQL externo nos testes (ex.: CI ou banco local)
TEST_DB_JDBC_URL=jdbc:postgresql://localhost:5432/english_platform_test \
TEST_DB_USERNAME=english_platform \
TEST_DB_PASSWORD=test_password \
./mvnw verify

# 5. Subir aplicação em modo dev
./mvnw quarkus:dev
```

## Git Flow & Commits Fracionados

```bash
# Nova feature a partir de develop
git checkout develop && git checkout -b feature/<escopo>

# Commits atômicos e compiláveis (Conventional Commits)
git commit -m "feat(<escopo>): ..."
git commit -m "test(<escopo>): ..."

# Integração em develop preservando o histórico da feature
git checkout develop && git merge --no-ff feature/<escopo>

# Release para main
git checkout -b release/v1.0.0 develop
git checkout main && git merge --no-ff release/v1.0.0 && git tag -a v1.0.0 -m "Release v1.0.0"
git checkout develop && git merge --no-ff release/v1.0.0
```
