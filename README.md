# InsightFlow CTI

**Projeto Integrador II — SENAI "Roberto Mange"**
Tecnologia em Análise e Desenvolvimento de Sistemas · Módulo F1 · 2º semestre
Demanda 2026/02 1.32_23 — *Tratamento e Análise de Dados Comerciais para Geração
de Insights Estratégicos*
Empresa parceira: **Provedor CTI — Cti Comunicação de Dados e Tecnologia LTDA**

---

## Entrega da Sprint 2

**Versão avaliada:** tag [`sprint-2`](https://github.com/sqlalan/InsightFlow/tree/sprint-2).

### Objetivo

Front-End em Vue 3 navegável, com as telas Home pública, Login, Dashboard,
Upload e Relatórios, e um projeto Spring Boot criado e iniciando sem erros.

Fluxo: **Home pública → Login → área interna (Dashboard / Upload / Relatórios)**.

### Tecnologias e versões

| Camada | Tecnologia | Versão |
| ------ | ---------- | ------ |
| Front-End | Vue | 3.5 |
| | Vue Router | 4.6 |
| | Vite | 8.2 |
| | Pinia | 4.0 |
| | Chart.js | 4.5 |
| | Tailwind CSS | 4.3 |
| | Node.js / npm | 20.19+ (testado com 25.7 / 11.12) |
| Back-End | Java (JDK) | 21+ |
| | Spring Boot | 3.4.2 |
| | Maven | via wrapper `mvnw` (não precisa instalar) |
| Dados | Python + Pandas | 3 (bibliotecas em `analytics-python/requirements.txt`) |

### Executar o Front-End

```bash
cd frontend-vue
npm install      # instala as dependências
npm run dev      # abre em http://localhost:5173
```

Não é preciso subir o Back-End para navegar: sem a API no ar, Dashboard e
Relatórios mostram **dados simulados** e um aviso indicando isso.

### Iniciar o Spring Boot

```bash
cd backend-java
./mvnw spring-boot:run -Dspring-boot.run.profiles=local     # Linux/macOS/Git Bash
mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=local   # Windows (cmd/PowerShell)
```

> **Use o perfil `local`.** Ele sobe com banco H2 em memória. Sem o perfil, a
> aplicação tenta conectar no PostgreSQL de produção, cujas credenciais não
> ficam no repositório. A aplicação está pronta quando o log mostrar
> `Started CtiInsightsApplication`.

### Telas entregues

| Rota | Tela | O que tem |
| ---- | ---- | --------- |
| `/` | Home pública | Apresentação do InsightFlow CTI, funcionalidades (Upload, Dashboard, Relatórios) e botão que leva ao Login. Sem sidebar. |
| `/login` | Login | E-mail, senha e botão "Entrar". Validação só no navegador; autenticação real fica para as próximas sprints. |
| `/dashboard` | Dashboard | Gráficos da planilha escolhida (lido do JSON que o Python gravou): 5 cartões, 5 gráficos (segmento, nível, consultor, serviço, mês), maiores clientes, insights e a carteira editável. |
| `/upload` | Upload | Seleção da planilha (.xlsx/.xls), nome do arquivo, status da leitura e prévia dos dados. |
| `/relatorios` | Relatórios | Qualidade dos dados (registros, campos vazios, duplicidades), histórico de processamento, insights e exportação em CSV. |

A sidebar (`PainelNav.vue`) fica em todas as telas da área interna.

### Correspondência com a estrutura sugerida

O repositório já estava publicado (Vercel + Render) com os nomes abaixo; renomear
as pastas quebraria o deploy, então mantivemos os nomes e registramos a
correspondência:

| Sugerido nas orientações | Neste repositório |
| ------------------------ | ----------------- |
| Nome "Sistema CTI Insights" | **InsightFlow CTI** (nome escolhido pela equipe) |
| `frontend/` | `frontend-vue/` |
| `backend/` | `backend-java/` |
| `python/` | `analytics-python/` |
| `evidencias/` | `evidencias/` |
| `components/Header.vue` | `components/layout/AppHeader.vue` |
| `components/Sidebar.vue` | `components/layout/PainelNav.vue` |
| `components/CardIndicador.vue` | `components/dashboard/CardIndicador.vue` |
| `components/UploadArquivo.vue` | `components/upload/UploadPlanilha.vue` |

O Back-End já tem Controller, Service e Repository, adiantados para as próximas
sprints; não são exigidos nesta.

Integrantes e responsabilidades: ver [Responsabilidades da equipe](#responsabilidades-da-equipe).
Evidências: pasta [`evidencias/`](evidencias/).

---

## O problema

A CTI mantém a carteira de clientes em planilhas Excel preenchidas manualmente
por consultores diferentes. O mesmo segmento aparece como `"IND."`, `"Industria"`
e `"INDUSTRIA"`; há campos em branco, códigos repetidos e capitalização
misturada. O dado existe, mas é operacional: ninguém consegue responder quais
segmentos concentram mais clientes, quais serviços são mais contratados ou como
a carteira se distribui entre os níveis A, B e C.

**Pergunta-guia:** como transformar essa planilha em um sistema web que trata os
dados automaticamente e mostra insights estratégicos para a empresa?

## A solução

Um sistema web que recebe a planilha como ela é, padroniza os dados com rotinas
em Python, guarda tudo em banco na nuvem, calcula estatísticas e apresenta os
insights em um dashboard.

```
Planilha  →  Vue 3       →  Spring Boot  →  Python        →  PostgreSQL  →  Dashboards
Excel        (Front-end)    (API Java)      (Ciência de      (Neon)         (Chart.js)
             na Vercel      no Render       Dados, Render)
```

## Hipóteses do projeto

1. É possível padronizar automaticamente planilhas preenchidas de forma
   inconsistente com rotinas de tratamento em Python.
2. Um sistema web com upload e geração automática de gráficos substitui a
   análise manual feita hoje.
3. Cruzando segmento, nível A/B/C e faixa de faturamento é possível identificar
   padrões e oportunidades comerciais hoje invisíveis.
4. A solução pode ser construída e publicada usando apenas ferramentas gratuitas.

**Limite assumido:** a qualidade dos insights depende da qualidade dos dados
recebidos. Quando há campos faltando, o próprio sistema gera um insight de
qualidade de dados apontando o que ficou de fora — em vez de esconder a
limitação.

---

## Estrutura do repositório

```
InsightFlow/
├── frontend-vue/       [Vue 3 + Vite + Tailwind + Chart.js]
│   ├── src/
│   │   ├── components/   home/, layout/, upload/, dashboard/
│   │   ├── views/        HomeView, LoginView, UploadView, DashboardView, RelatoriosView
│   │   ├── stores/       uploadStore.js (Pinia: leitura e prévia da planilha)
│   │   ├── router/       rotas + título da página
│   │   └── services/     api.js (axios + tratamento de erro)
│   ├── package.json
│   └── vite.config.js
├── backend-java/       [Spring Boot 3 + JPA]
│   ├── src/main/java/br/senai/ctiinsights/
│   │   ├── controller/  services/  repository/  domain/  dto/  exception/  config/
│   ├── src/main/resources/db/migration/   migrações do Flyway (V1 a V4)
│   ├── src/test/java/   testes da validação da planilha e das faixas
│   ├── Dockerfile       imagem publicada no Render
│   └── pom.xml
├── analytics-python/   [Python + FastAPI + Pandas + SciPy + SQLAlchemy]
│   ├── api.py          rotas /saude, /etl, /testar e /lotes (FastAPI)
│   ├── main.py         processar_lote: trata, calcula e grava
│   ├── limpeza.py  analise.py  insights.py   (T do ETL)
│   ├── banco.py  config.py  testar_conexao.py (L do ETL: PostgreSQL)
│   ├── amostras/       clientes.json para testar o /testar
│   ├── tests/          testes do tratamento e do ETL (unittest)
│   ├── exemplos/       modelo da aula para testar o upload (dados fictícios)
│   └── requirements.txt
├── database/           [PostgreSQL]
│   └── schema.sql
├── evidencias/         prints da entrega da Sprint 2
├── docs/
│   ├── diagrama/       diagrama-classes.png
│   └── prototipos/     telas do sistema em .png
├── render.yaml        os dois serviços do Render (API Java e Python)
└── testes/            testar_tudo.py: confere Java, Python e banco publicados
```

---

## Como rodar

O caminho de uma planilha segue o roteiro das aulas 10 e 11:

```
Vue (valida) -> Spring POST /api/uploads/validadas (valida de novo)
             -> PythonEtlService: POST /etl -> FastAPI (limpa, calcula e GRAVA no banco)
```

Por isso são três programas ligados ao mesmo PostgreSQL. O perfil `local` do
Spring (H2 em memória) serve para testar login e CRUD, mas o upload precisa do
PostgreSQL, porque é o Python que grava o lote.

### 0. Banco local (uma vez)

```bash
docker run -d --name cti-postgres -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=ctiinsights -p 5432:5432 postgres:17
```

Os valores padrão do Spring e do Python já apontam para esse banco
(`localhost:5432/ctiinsights`, usuário e senha `postgres`).

### 1. Serviço Python (FastAPI)

```bash
cd analytics-python
python -m venv .venv && .venv\Scripts\activate     # Mac/Linux: source .venv/bin/activate
pip install -r requirements.txt
copy .env.example .env                               # Mac/Linux: cp
uvicorn api:app --port 8000
```

Confira `http://localhost:8000/saude` (`{"status":"ok"}`) e teste sem banco em
`http://localhost:8000/docs` → `POST /testar` com `amostras/clientes.json`.

### 2. API

```bash
cd backend-java
export AUTH_ADMIN_EMAIL="admin@exemplo.com"
export AUTH_ADMIN_PASSWORD="<sua senha com pelo menos 8 caracteres>"
./mvnw spring-boot:run          # PostgreSQL local; com -Dspring-boot.run.profiles=local usa H2 (sem upload)
```

No Windows (PowerShell/cmd), use `mvnw.cmd` no lugar de `./mvnw`. Não é preciso
instalar Maven: o wrapper baixa a versão certa na primeira execução — só o
**JDK 21+** precisa estar instalado.

A API chama o Python em `ETL_URL` (padrão `http://localhost:8000/etl`); no Render
usa-se `ETL_BASE_URL`, o endereço do serviço sem `/etl`. Se o `ETL_API_KEY` do
Python estiver preenchido, defina `ETL_API_KEY` (ou `ETL_KEY`) com o mesmo valor
na API.
Sem o Python ligado, o envio responde "Não foi possível falar com o serviço Python".

### 3. Front-end

```bash
cd frontend-vue
npm install
cp .env.example .env.development
npm run dev
```

Telas: `/` landing · `/login` · `/upload` envio da planilha · `/dashboard` indicadores ·
`/relatorios` histórico, insights e exportação.

### 4. Testes

```bash
cd analytics-python && python -m unittest discover tests   # tratamento e JSON do dashboard
cd backend-java && ./mvnw test                               # validação, envio ao Python e faixas
```

### Modelo da planilha

O cabeçalho segue o modelo da aula: `codigo_cliente`, `nome_cliente`, `consultor`,
`segmento`, `nivel_cliente`, `faturamento_anual`, `servicos_contratados`,
`data_contratacao`, `cidade`, `uf`. Para testar, envie
`analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx`. Quem lê a planilha é o
navegador: os sinônimos de cabeçalho aceitos ficam em `COLUNAS`, no `uploadStore.js`.
O `limpeza.py` também os conhece (`equivalentes`) para o modo de estudo, que lê o
`.xlsx` direto: `python analise.py --entrada exemplos/... --saida output`.

---

## Responsabilidades da equipe

| Integrante | Responsabilidade | Evidência no repositório |
| ---------- | ---------------- | ------------------------ |
| **Alan Muterle da Silva** | Consolidação da entrega, repositório e cadastro na SAGA. Publicação nos serviços gratuitos | histórico do Git, `README.md`, `docs/DEPLOY.md`, `testes/testar_tudo.py`, `frontend-vue/vercel.json` |
| **Raphael Reche** | Levantamento da problemática junto à CTI: uso atual da planilha, evidências de inconsistência e consequências. Confidencialidade dos dados e LGPD | seção [O problema](#o-problema), seção [Confidencialidade](#confidencialidade), `analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx` |
| **Rogerio Bertolino** | Formulação e teste das hipóteses. Rotinas de tratamento e análise estatística dos dados | `analytics-python/limpeza.py`, `analytics-python/analise.py`, `analytics-python/insights.py`, `analytics-python/graficos.py`, `analytics-python/tests/test_limpeza.py` |
| **Maycol Ticona** | Modelagem das classes do domínio e diagrama. Implementação da API e do banco | `docs/diagrama/diagrama-classes.png`, `backend-java/src/main/java/br/senai/ctiinsights/domain/`, `database/schema.sql`, `backend-java/src/test/java/` |
| **Yasmin Bertolino** | Fluxo do usuário e protótipos das telas. Interface em Vue e gráficos do dashboard | `docs/prototipos/`, `frontend-vue/src/views/`, `frontend-vue/src/components/` |

| Item | Onde está |
| ---- | --------- |
| Repositório | https://github.com/sqlalan/InsightFlow |
| Branch de desenvolvimento | `projeto-integrador` (produção: `main`) |
| Pasta do diagrama | `docs/diagrama/` — arquivo `diagrama-classes.png` |
| Pasta dos protótipos | `docs/prototipos/` — 9 telas em `.png` (ver [`docs/README.md`](docs/README.md)) |

---

## O papel de cada disciplina

| UC | O que entrega | Onde está |
| -- | ------------- | --------- |
| **Frameworks Front-end** | telas de upload, dashboard e relatórios, 4 gráficos, Pinia, layout responsivo, consumo da API com tratamento de erro | `frontend-vue/` |
| **Desenvolvimento Back-end** | modelo de classes, CRUD REST completo, 3 exceções customizadas, chamada do Python por HTTP (`PythonEtlService` → FastAPI), CORS | `backend-java/` |
| **Ciência de Dados** | padronização da planilha, estatística descritiva, testes de hipótese, correlação, 6 gráficos, lista de insights | `analytics-python/` |
| **Automação Industrial** | integração entre sistemas, dashboards como painel de monitoramento, histórico de processamento | `backend-java/` (`TelemetriaService`), `frontend-vue/` (Relatórios) |
| **Computação em Nuvem** | publicação em Vercel (Vue) + Render (Spring Boot em Docker e FastAPI) + Neon (PostgreSQL), deploy automático a cada merge na `main`, migrações Flyway, variáveis de ambiente, HTTPS, health check | `render.yaml`, `docs/DEPLOY.md`, `testes/testar_tudo.py`, `frontend-vue/vercel.json`, `backend-java/Dockerfile` |
| **Relações Humanas e Cidadania** | divisão de tarefas, confidencialidade dos dados da CTI, reflexão sobre LGPD | seção [Confidencialidade](#confidencialidade) |

---

## O que o tratamento resolve

| Na planilha da CTI | Depois do tratamento |
| ------------------ | -------------------- |
| `"IND."`, `"Industria"`, `"INDUSTRIA"`, `"industria "` | `Indústria` |
| `"a"`, `" B"`, `"Nivel A"`, `"classe c"` | `A`, `B`, `C` |
| `"R$ 1.250.000,00"`, `"1,2 mi"`, `"90 mil"`, `"Ate 360 mil"` | valor numérico em reais |
| `"Link Dedicado; cloud / TELEFONIA"` | lista de três serviços padronizados |
| código CTI repetido | mantém o registro mais recente e reporta a duplicidade |
| linha sem código | descartada, com aviso na tela de upload |

## Análises geradas

- Tendência central e dispersão do faturamento (média, mediana, moda, desvio
  padrão, quartis), no total e por segmento e nível.
- **Shapiro-Wilk** — testa se o faturamento segue distribuição normal, o que
  decide se média ou mediana descreve melhor a carteira.
- **Qui-quadrado** — testa associação entre segmento de atuação e nível do
  cliente.
- **Correlação de Pearson e Spearman** entre faturamento e número de serviços
  contratados.
- Seis gráficos: barras, pizza, linha, dispersão, histograma e boxplot.

---

## Publicação

| Camada | Serviço | Plano | Endereço |
| ------ | ------- | ----- | -------- |
| Front-end (Vue) | Vercel | Hobby (gratuito) | https://insightflow-cti.vercel.app |
| API Java (Spring Boot) | Render, imagem Docker (`backend-java/Dockerfile`) | Free | https://insightflow-zq55.onrender.com |
| Python (FastAPI) | Render, runtime Python | Free | — (só a API Java chama) |
| Banco (PostgreSQL) | Neon | Free | — |

Java e Python são dois serviços separados no Render, descritos no
[`render.yaml`](render.yaml) e ligados por HTTP: a API chama o `POST /etl` do
Python com a chave `ETL_API_KEY`. A Vercel e o Render publicam sozinhos a cada
merge na `main`; não há GitHub Actions. Ao iniciar, o Spring aplica as migrações
do Flyway no Neon. Nenhuma credencial está no repositório: tudo vem de variável
de ambiente cadastrada em cada serviço (os modelos estão nos `.env.example`).

No plano gratuito do Render, um serviço sem acesso por 15 minutos é desligado.
O primeiro acesso depois disso demora até cerca de 2 minutos.

O passo a passo está em [docs/DEPLOY.md](docs/DEPLOY.md), na seção
"Ambiente Render + Neon + Vercel"; a seção da Azure é o roteiro da aula, que não
foi usado na publicação final. Depois de publicar, confira tudo com
`python testes/testar_tudo.py --back <url-java> --python <url-python>`.

## Confidencialidade

A planilha real da CTI **não é versionada**. O `.gitignore` bloqueia `*.xlsx`,
`*.xls` e `*.csv`, e todo o desenvolvimento usa a planilha modelo da aula
(`analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx`), com dados
fictícios — é o único `.xlsx` liberado no `.gitignore`.

## Pendências conhecidas

- Consultores pedem conta em `/cadastro` e o administrador (definido por
  ambiente) aprova ou bloqueia em `/usuarios`. As sessões ficam em memória e são
  invalidadas ao reiniciar a API, o que no Render gratuito acontece depois de
  15 minutos sem uso: é preciso entrar de novo. Recuperação de senha, SSO e
  autenticação em dois fatores ainda não estão implementados.
- Links de "Esqueci minha senha", termos e privacidade apontam para `#`.

O roteiro completo para Windows, com exemplos de chamadas e explicação das
camadas, está em [backend-java/EXECUCAO_E_ARQUITETURA.md](backend-java/EXECUCAO_E_ARQUITETURA.md).
