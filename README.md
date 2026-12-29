# English Teacher Student Management Platform

Backend em **Kotlin (JVM 21)** + **Quarkus** + **PostgreSQL/Flyway** projetado com **Arquitetura Limpa / Hexagonal**, **SOLID**, **DRY rigoroso** e **Git Flow** para gestão completa de alunos de um professor independente de inglês.

## Arquitetura em Camadas

```text
src/main/kotlin/com/englishplatform/
├── domain/          # Kotlin puro: entidades, value objects, máquinas de estado, strategies, factories, specs e portas
├── application/     # Casos de uso puros (sem anotações HTTP/JPA) e handlers de eventos de domínio
├── adapters/        # Borda REST (Jakarta RS, Bean Validation, DTOs, mappers e Problem Details centralizado)
└── infrastructure/  # Quarkus CDI, @ConfigMapping, Flyway, entidades JPA, Panache repositories e adapters externos
```

## Requisitos Locais
- **JDK 21** (Corretto, Temurin ou Oracle JDK 21)
- **PostgreSQL 16** (para execução da aplicação; nos testes `@QuarkusTest`, o projeto sobe automaticamente PostgreSQL real via `embedded-postgres` ou conecta via `TEST_DB_JDBC_URL`)

## Como Executar

```bash
# 1. Configurar variáveis de ambiente (nunca commitar .env)
cp .env.example .env

# 2. Rodar apenas testes unitários puros (JUnit 5 + MockK)
./mvnw test

# 3. Rodar suite completa incluindo @QuarkusTest com PostgreSQL real
./mvnw verify

# 4. Rodar em modo dev (Quarkus)
./mvnw quarkus:dev
```

## Fluxo Git Flow

```bash
# Criar nova feature a partir de develop
git checkout develop
git checkout -b feature/<escopo>

# Commits fracionados e atômicos (Conventional Commits)
git commit -m "feat(<escopo>): ..."
git commit -m "test(<escopo>): ..."

# Merge via PR para develop (preservando histórico de feature)
git checkout develop
git merge --no-ff feature/<escopo>

# Release para main
git checkout -b release/v1.0.0 develop
git checkout main && git merge --no-ff release/v1.0.0 && git tag -a v1.0.0 -m "Release v1.0.0"
git checkout develop && git merge --no-ff release/v1.0.0
```
