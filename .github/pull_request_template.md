## Resumo da Entrega
- **Tipo:** `feat` | `fix` | `refactor` | `test` | `docs` | `ci`
- **Branch origem -> destino:** `feature/<escopo>` -> `develop`
- **Modelo responsável:** Orquestração (Gemini Carbon / DeepSeek Pro) | Execução (Helium / DeepSeek Flash)

## O que foi alterado
- [ ] Camada de Domínio (modelos imutáveis, value objects, políticas, portas)
- [ ] Camada de Aplicação (casos de uso e handlers de eventos)
- [ ] Camada de Adaptadores (REST, DTOs com Bean Validation, mappers)
- [ ] Camada de Infraestrutura (Flyway migrations, entidades JPA, Panache repositories, adapters externos)
- [ ] Testes unitários (JUnit 5 + MockK) e/ou `@QuarkusTest`

## Checklist Rigoroso Anti-Duplicação (DRY) e Arquitetura
- [ ] **Zero entidades JPA/Panache expostas** nos endpoints REST ou nos casos de uso.
- [ ] **Zero regra de negócio em controllers** (`adapters/web`).
- [ ] **Zero duplicação de lógica de negócio, validação, conversão de fuso horário ou mapeamento**; comportamentos compartilhados extraídos apenas com coesão real.
- [ ] **Constantes, enums de domínio, datas UTC (`Instant`) e DTOs/mappers centralizados** em ponto único de verdade.
- [ ] **Invariantes e máquinas de estado validadas** com tratamento explícito via `DomainError` / `DomainResult`.
- [ ] **Transações e idempotência** garantidas para débito de créditos, cobranças e webhooks.
- [ ] **Nenhum segredo commitado**; toda configuração sensível via variáveis de ambiente.
- [ ] **Commits atômicos e compiláveis** seguindo Conventional Commits.

## Evidências de Verificação
```bash
./mvnw test
./mvnw verify
```
