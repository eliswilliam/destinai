# Guia de Configuração e Operação no Neon (PostgreSQL 17 Serverless) — Destinaí

## 1. Criação do Projeto e Região
1. No console do Neon ou via Neon CLI, crie o projeto na região **South America East (São Paulo — `aws-sa-east-1`)** com **PostgreSQL 17**:
   ```bash
   neonctl projects create --name destinai-prod --region-id aws-sa-east-1 --pg-version 17
   ```
2. Configure o **Autosuspend** do compute:
   - Branch `main` (Produção): `suspend_timeout_seconds = 300` (5 min), escala `0.25` a `2.0` CU.
   - Branch `dev` e branches de PR: `suspend_timeout_seconds = 60` (1 min), escala `0.25` a `0.5` CU.

## 2. Strings de Conexão: POOLED vs DIRECT
- **`DATABASE_URL` (POOLED — Runtime do Ktor):**
  ```text
  postgresql://app_rw:<SENHA>@ep-destinai-pooler.sa-east-1.aws.neon.tech/destinai?sslmode=require&channel_binding=require&prepareThreshold=0
  ```
  - Passa pelo PgBouncer do Neon em modo `transaction`.
  - O parâmetro `prepareThreshold=0` garante que o driver JDBC nunca execute `PREPARE`/`DEALLOCATE` de sessão.
- **`DATABASE_URL_DIRECT` (DIRECT — Flyway DDL, `pg_dump`, manutenção):**
  ```text
  postgresql://destinai_migrator:<SENHA>@ep-destinai.sa-east-1.aws.neon.tech/destinai?sslmode=require&channel_binding=require
  ```

## 3. Gerenciamento de Branches (Neon CLI)
- **Criar branch de desenvolvimento (`dev`):**
  ```bash
  neonctl branches create --project-id <PROJECT_ID> --name dev --parent main
  ```
- **Criar branch efêmero por Pull Request no CI (GitHub Actions):**
  ```bash
  neonctl branches create --project-id <PROJECT_ID> --name pr-${PR_NUMBER} --parent main
  ```
- **Resetar branch `dev` a partir de `main`:**
  ```bash
  neonctl branches reset <DEV_BRANCH_ID> --project-id <PROJECT_ID> --parent
  ```
- **Apagar branch efêmero após merge do PR:**
  ```bash
  neonctl branches delete pr-${PR_NUMBER} --project-id <PROJECT_ID>
  ```

## 4. Backup, Point-in-Time Recovery (PITR) e `pg_dump`
- **Restauração Instantânea (PITR via Branch):**
  ```bash
  neonctl branches create --project-id <PROJECT_ID> --name restore-pitr --parent main --time "2026-11-27T15:00:00Z"
  ```
- **Rotina de Backup Lógico (`pg_dump` sempre via `DATABASE_URL_DIRECT`):**
  ```bash
  pg_dump "$DATABASE_URL_DIRECT" --format=custom --schema=app --no-owner --no-acl --file=destinai_app_backup.dump
  ```

## 5. Evolução de Schema Sem Downtime (Expand / Contract) e Rollback
1. **Fase Expand (Migração `Vn`):** Adicionar novas colunas sempre `NULLABLE` ou com `DEFAULT` constante; criar índices com `CREATE INDEX IF NOT EXISTS`; manter colunas antigas intactas.
2. **Deploy da Aplicação:** O backend grava tanto no formato antigo quanto no novo (dual-write) e lê do novo com fallback.
3. **Backfill em Lotes:** Atualizar registros antigos em transações curtas compatíveis com o pooler.
4. **Fase Contract (Migração `Vn+1`):** Remover colunas antigas apenas após todas as instâncias da API estarem na versão nova.
5. **Rollback Rápido no Neon:** Caso uma migração falhe em staging/PR, basta resetar o branch (`neonctl branches reset`); em produção, migrações de reversão (`U` / forward-fix) ou promoção de branch PITR.
