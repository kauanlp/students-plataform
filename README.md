# My English Studio — Student Management Platform

Plataforma completa (**Backend Kotlin 21 + Quarkus 3.15 LTS + PostgreSQL/Flyway + Amazon S3** e **Frontend React 18 + TypeScript + Vite**) para gestão operacional, pedagógica e financeira de um professor independente de inglês.

## Arquitetura em Camadas

- **Backend (`src/main/kotlin/com/englishplatform/`):** Arquitetura Limpa / Hexagonal estrita (1 classe/interface/enum por arquivo):
  - `domain/` — Kotlin puro (modelos imutáveis, máquinas de estado, Strategies, Factories, Validation Chain, Portas — incluindo `FileStoragePort`).
  - `application/` — Casos de uso transacionais, idempotência financeira, geração de URLs pré-assinadas do S3 e handlers de eventos.
  - `adapters/web/` — API REST (`/api/v1/...`), Bean Validation e tratamento centralizado de erros.
  - `infrastructure/` — Quarkus CDI, `@ConfigMapping`, Flyway (`V1`–`V5`), Hibernate/Panache DAOs, `S3FileStorageAdapter` (AWS SDK v2 SigV4) e adapters de notificação.
- **Frontend (`frontend/src/`):** React + TypeScript estrito em camadas (`domain/`, `application/`, `infrastructure/`, `ui/`) com calendário interativo drag-and-drop, prévia de conflitos em tempo real, atualização otimista com rollback e upload direto ao S3 via Presigned URL.

---

## Execução Local

```bash
# 1. Frontend (abre imediatamente em Modo Demo ou conectado à API local)
cd frontend
npm install
npm run dev
# Acesse: http://localhost:5173

# 2. Backend + PostgreSQL 16 + LocalStack S3 via Docker Compose
docker compose up -d postgres localstack-s3
export JAVA_HOME=/Users/kauanlp/Library/Java/JavaVirtualMachines/corretto-21.0.9/Contents/Home
export DB_PASSWORD=dev_password
./mvnw quarkus:dev

# 3. Rodar todas as suítes de teste (Backend + PostgreSQL real + Frontend Vitest)
./mvnw verify -B
cd frontend && npm test && npm run build
```

---

## Deploy na AWS (Amplify + S3 + App Runner + RDS PostgreSQL)

### 1. Frontend no AWS Amplify Hosting
O repositório já inclui [`amplify.yml`](./amplify.yml) na raiz:
1. No console do **AWS Amplify**, clique em **Create new app** → conecte o repositório GitHub `kauanlp/students-plataform` (branch `main`).
2. Em **Environment variables** do Amplify, defina:
   - `VITE_API_BASE_URL` = `https://<sua-api-apprunner>.awsapprunner.com/api/v1`
   - `VITE_DEFAULT_API_MODE` = `http`
   - `VITE_TEACHER_TIMEZONE` = `America/Sao_Paulo`
3. Em **Hosting → Rewrites and redirects**, adicione a regra SPA:
   - Source: `</^[^.]+$|\.(?!(css|gif|ico|jpg|js|png|txt|svg|woff|woff2|ttf|map|json|webp)$)([^.]+$)/>`
   - Target: `/index.html` · Type: `200 (Rewrite)`

### 2. Arquivos no Amazon S3 (Materiais Didáticos e Comprovantes)
1. Crie um bucket S3 privado/controlado (ex.: `my-english-studio-assets` em `us-east-1`).
2. Configure o **CORS** do bucket S3 para permitir upload direto (`PUT`) via Presigned URL a partir do domínio do Amplify:
   ```json
   [
     {
       "AllowedHeaders": ["Content-Type"],
       "AllowedMethods": ["GET", "PUT", "HEAD"],
       "AllowedOrigins": [
         "http://localhost:5173",
         "https://*.amplifyapp.com"
       ],
       "ExposeHeaders": ["ETag"],
       "MaxAgeSeconds": 3000
     }
   ]
   ```
3. Anexe uma **IAM Policy** mínima à Role do backend (App Runner / ECS Task Role):
   ```json
   {
     "Version": "2012-10-17",
     "Statement": [
       {
         "Effect": "Allow",
         "Action": ["s3:PutObject", "s3:GetObject", "s3:HeadObject"],
         "Resource": "arn:aws:s3:::my-english-studio-assets/*"
       }
     ]
   }
   ```

### 3. Banco Relacional (PostgreSQL) e Backend Quarkus
- **Banco de Dados:** crie uma instância **Amazon RDS for PostgreSQL 16** (`db.t4g.micro`) ou **Neon / Supabase PostgreSQL** (plano gratuito). O Flyway aplica automaticamente as migrations `V1`–`V5` na subida.
- **Backend (`Dockerfile` incluso):** publique a imagem no **Amazon ECR** e crie um serviço no **AWS App Runner** (porta `8080`, healthcheck `/q/health/ready`) com as variáveis:
  - `DB_JDBC_URL=jdbc:postgresql://<host-rds-ou-neon>:5432/english_platform`
  - `DB_USERNAME=...` / `DB_PASSWORD=...`
  - `CORS_ALLOWED_ORIGINS=https://main.<app-id>.amplifyapp.com`
  - `PLATFORM_STORAGE_PROVIDER=S3`
  - `AWS_REGION=us-east-1`
  - `AWS_S3_BUCKET=my-english-studio-assets`
