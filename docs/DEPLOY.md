# Deploy do InsightFlow CTI

## Ambiente Render + Neon + Vercel

O [Blueprint](../render.yaml) descreve os dois serviços do Render. Em serviços
existentes, configure as variáveis no painel e aplique os deploys na ordem abaixo.
Os valores de banco e as chaves ficam nas configurações dos serviços.

1. **FastAPI.** Raiz `analytics-python`, build `pip install -r requirements.txt`,
   start `uvicorn api:app --host 0.0.0.0 --port $PORT` e saúde em `/saude`.
   Configure `DB_HOST`, `DB_NAME`, `DB_USER`, `DB_PASSWORD`, `DB_SSLMODE=require`
   e `ETL_API_KEY`. Use o mesmo PostgreSQL do Spring.
2. **Spring Boot.** Raiz `backend-java`, Dockerfile `./Dockerfile`, contexto `.`
   e saúde em `/api/health`. Use `DB_URL` para a URL JDBC do pooler do Neon e
   `DB_MIGRATION_URL` para a conexão direta. Informe `DB_USERNAME`,
   `DB_PASSWORD`, `AUTH_ADMIN_EMAIL` e `AUTH_ADMIN_PASSWORD`. Configure
   `ETL_BASE_URL` com a URL HTTPS do FastAPI sem barra final, `ETL_API_KEY`
   com a mesma chave do FastAPI e `CORS_ORIGINS` com a origem exata da Vercel.
   O Flyway aplica as migrações ao inicializar o Spring Boot.
3. **Vercel.** Raiz `frontend-vue`. O build usa a API em
   `https://insightflow-zq55.onrender.com` por padrão. Ao usar outro backend,
   defina `VITE_API_URL` com a URL HTTPS do Spring Boot sem `/api` no fim.
   Confira a rota `/login` e o dashboard com uma conta autorizada.

## Roteiro da aula no Azure

Roteiro da aula "Deploy na prática" adaptado a este repositório. Siga na ordem e
marque cada passo. Onde o InsightFlow é diferente do slide, o texto avisa com **⚠**.

| Parte  | No computador                     | Na internet |
| ------ | --------------------------------- | ----------- |
| Site   | `npm run dev` → localhost:5173    | Vercel → `https://<projeto>.vercel.app` |
| Java   | `mvnw spring-boot:run` → :8080    | Azure → `https://cti-api-SEUNOME.azurewebsites.net` |
| Python | `uvicorn api:app` → :8000         | Azure → `https://cti-python-SEUNOME.azurewebsites.net` |
| Banco  | PostgreSQL local (Docker)         | Azure Database for PostgreSQL (Flexible Server) |

**⚠ Pastas:** o plano de ensino fixou `frontend-vue/` e `backend-java/`. Onde o
slide diz `frontend`, use `frontend-vue`; onde diz `backend`, use `backend-java`.
A pasta `analytics-python/` tem o mesmo nome do slide.

O `.env` não vai para o GitHub: tudo que está nele é cadastrado de novo em
**Variáveis de ambiente** de cada Aplicativo Web.

---

## Passo 0 · Preparar

- [ ] `frontend-vue/vercel.json` já existe no repositório, com o rewrite que faz o F5 funcionar.
- [ ] Builds de conferência:
  ```bash
  cd frontend-vue && npm install && npm run build          # "built in ..."
  cd ../backend-java && ./mvnw clean package -DskipTests   # BUILD SUCCESS (Windows: mvnw.cmd)
  cd ../analytics-python && pip install -r requirements.txt
  ```
- [ ] `git status` sem nenhum `.env` na lista. Depois, commit e push.
- [ ] Gere os segredos e anote num bloco de notas (nunca no código, no GitHub ou em prints):
  ```bash
  python -c "import secrets; print(secrets.token_urlsafe(48))"
  ```
  - **SEGREDO_ETL**: vai em `ETL_KEY` (Java) e em `ETL_API_KEY` (Python), o mesmo valor nos dois.
  - **ADMIN_EMAIL** e **ADMIN_PASSWORD**: a conta que aprova os consultores (8+ caracteres).
  - **SENHA_BANCO**: a senha do PostgreSQL da Azure.
  - **⚠ JWT_SECRET não é usado:** o login do InsightFlow não usa JWT. Pode pular.

## Passo 1 · Banco PostgreSQL (portal.azure.com)

Os recursos já foram criados antes, então confira se está assim:

- [ ] Servidor flexível do PostgreSQL, região **Brazil South** (a mesma em tudo).
- [ ] Rede → Acesso público: **Permitir acesso público de qualquer serviço do Azure** ✔ e **seu IP atual** ✔.
- [ ] Bancos de dados → um banco chamado `ctiinsights`.
- [ ] Anote o host: `<servidor>.postgres.database.azure.com`.

O Java aplica as migrações do Flyway ao iniciar. O
Python grava nelas depois, então **ligue o Java antes do primeiro upload**.

## Passo 2 · Python (Aplicativo Web)

- [ ] Criar um recurso → Aplicativo Web: grupo `rg-cti`, nome `cti-python-SEUNOME`,
      Código · **Python 3.12** · Linux · mesma região · plano `plano-cti` **Gratuito F1**.
- [ ] Configurações → Variáveis de ambiente (uma por uma) → Aplicar:

  | Variável | Valor |
  | -------- | ----- |
  | `DB_HOST` | `<servidor>.postgres.database.azure.com` |
  | `DB_PORT` | `5432` |
  | `DB_NAME` | `ctiinsights` |
  | `DB_USER` | o usuário administrador do servidor |
  | `DB_PASSWORD` | SENHA_BANCO |
  | `DB_SSLMODE` | `require` |
  | `ETL_API_KEY` | SEGREDO_ETL |
  | `SCM_DO_BUILD_DURING_DEPLOYMENT` | `true` |

- [ ] Configurações → Configuração → Comando de inicialização:
  `python -m uvicorn api:app --host 0.0.0.0 --port 8000` → Salvar.
- [ ] Central de Implantação → GitHub → este repositório, branch **main** → Salvar.
- [ ] A Azure cria `.github/workflows/main_cti-python-SEUNOME.yml` (o 1º deploy falha: é normal).
      No GitHub, edite esse arquivo e troque **2 linhas**, mantendo os espaços do começo:

  | Antes | Depois |
  | ----- | ------ |
  | `run: pip install -r requirements.txt` | `run: pip install -r analytics-python/requirements.txt` |
  | `run: zip release.zip ./* -r` | `run: cd analytics-python && zip ../release.zip ./* -r` |

- [ ] Aba Actions ✔ verde → abrir `https://cti-python-SEUNOME.azurewebsites.net/saude` → `{"status":"ok"}`.

## Passo 3 · Java (Aplicativo Web)

- [ ] Criar um recurso → Aplicativo Web: grupo `rg-cti`, nome `cti-api-SEUNOME`,
      Código · **Java 21** · Java SE (Servidor Web Inserido) · Linux · plano `plano-cti` (o que já existe).
- [ ] Variáveis de ambiente:

  | Variável | Valor |
  | -------- | ----- |
  | `DB_URL` | `jdbc:postgresql://<servidor>.postgres.database.azure.com:5432/ctiinsights?sslmode=require` |
  | `DB_USER` | o usuário administrador do servidor |
  | `DB_PASSWORD` | SENHA_BANCO |
  | `ETL_URL` | `https://cti-python-SEUNOME.azurewebsites.net/etl` |
  | `ETL_KEY` | SEGREDO_ETL (igual ao `ETL_API_KEY` do Python) |
  | `ADMIN_EMAIL` | o e-mail do administrador |
  | `ADMIN_PASSWORD` | a senha do administrador |

  (`CORS_ORIGINS` fica para o passo 4. Os nomes antigos `DB_USERNAME`,
  `AUTH_ADMIN_EMAIL` e `AUTH_ADMIN_PASSWORD` também funcionam.)
- [ ] Central de Implantação → GitHub → mesmo repositório, branch **main** → Salvar.
- [ ] No `.github/workflows/main_cti-api-SEUNOME.yml`, troque **2 linhas** (**⚠ a pasta é `backend-java`**):

  | Antes | Depois |
  | ----- | ------ |
  | `run: mvn clean install` | `run: mvn -f backend-java/pom.xml clean package -DskipTests` |
  | `path: '${{ github.workspace }}/target/*.jar'` | `path: '${{ github.workspace }}/backend-java/target/*.jar'` |

  Confira também `java-version: '21'`.
- [ ] Aba Actions ✔ → `https://cti-api-SEUNOME.azurewebsites.net/api/health` → `{"status":"ok"}`
      (o primeiro start pode levar de 2 a 3 minutos).

**⚠ Workflows na branch main:** a Azure grava os dois `.yml` direto na `main` do
GitHub. Antes de continuar trabalhando na `projeto-integrador`, rode
`git pull origin main` para trazer os arquivos.

## Passo 4 · Vercel + CORS

O site já está na Vercel (Root Directory `frontend-vue`, produção = `main`). Em
Settings → Environment Variables:

- [ ] `VITE_API_URL` = `https://cti-api-SEUNOME.azurewebsites.net`
      **⚠ sem `/api` no fim** (o slide põe `/api`, mas o código do InsightFlow já
      escreve `/api/...` em cada rota; com `/api` na variável, vira `/api/api/...`).
- [ ] Deployments → Redeploy (variável nova só vale depois de um build novo).
- [ ] Na Azure, app `cti-api-SEUNOME` → Variáveis de ambiente →
      `CORS_ORIGINS` = `https://<projeto>.vercel.app` (**sem `/` no fim**) → Aplicar.

## Passo 5 · Testar (nesta ordem)

- [ ] `cti-python-.../saude` → `{"status":"ok"}`
- [ ] `cti-api-.../api/health` → `{"status":"ok"}`
- [ ] Site da Vercel → tela inicial
- [ ] Login com ADMIN_EMAIL e ADMIN_PASSWORD → entra, sem erro de CORS
- [ ] Enviar `analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx` →
      36 linhas, 32 válidas, **32 clientes e 61 contratos gravados**
- [ ] Dashboard → média **R$ 2.261.250,00**, mediana **R$ 1.470.000,00**, 5 gráficos;
      apertar F5 continua na tela
- [ ] Teste automático, do seu computador:
  ```bash
  python testes/testar_tudo.py --back https://cti-api-SEUNOME.azurewebsites.net \
      --python https://cti-python-SEUNOME.azurewebsites.net --email ADMIN_EMAIL --senha ADMIN_PASSWORD
  ```
  Resultado esperado: `0 FALHA`.

**Entrega:** link do site, link do `/api/health`, link do GitHub e um print do dashboard.

## Passo 6 · Erros comuns

| O que aparece | Como resolver |
| ------------- | ------------- |
| Actions ✘ `requirements.txt not found` | faltou trocar as 2 linhas do `.yml` do Python |
| Actions ✘ `no POM in this directory` | faltou trocar as 2 linhas do `.yml` do Java (pasta `backend-java`) |
| Python mostra a página padrão da Azure | falta o Comando de inicialização |
| Log: `Connection timed out` no banco | Rede do PostgreSQL: "Permitir acesso de serviços do Azure" |
| Log: `password authentication failed` | `DB_USER` ou `DB_PASSWORD` errados |
| Log: `Could not resolve placeholder` | faltou uma variável no Java (o nome aparece no erro) |
| `blocked by CORS policy` (F12) | `CORS_ORIGINS` = endereço exato da Vercel, sem `/` no fim |
| 404 em `/api/api/...` (F12) | tire o `/api` do fim do `VITE_API_URL` e faça Redeploy |
| Upload: "Não foi possível falar com o serviço Python" | `ETL_URL` errado ou Python parado: abra o `/saude` |
| Upload: "O serviço Python respondeu 401" | `ETL_KEY` (Java) diferente de `ETL_API_KEY` (Python) |
| Upload: "relation upload_lote does not exist" | o Java ainda não ligou nenhuma vez com esse banco: abra o `/api/health` e tente de novo |
| Login some depois de um tempo | o plano F1 reinicia a API e as sessões ficam em memória: entre de novo |

Onde olhar: GitHub → Actions · Azure → app → Fluxo de log · Vercel → Build Logs · site → F12 → Console.

Para não gastar créditos, pare o servidor do banco no portal quando não estiver usando.
