# InsightFlow CTI

**Projeto Integrador II · SENAI Roberto Mange**

Tecnologia em Análise e Desenvolvimento de Sistemas · 2º semestre de 2026

Empresa parceira: Provedor CTI — Cti Comunicação de Dados e Tecnologia LTDA.

O InsightFlow transforma planilhas da carteira comercial da CTI em indicadores de faturamento, distribuição de clientes, serviços contratados e insights. Consultores podem importar planilhas, acompanhar lotes e exportar a carteira. Administradores também gerenciam a aprovação e o bloqueio de contas.

## 1. Estrutura

| Pasta | Responsabilidade |
| --- | --- |
| [frontend-vue/](frontend-vue/README.md) | Interface Vue. Lê a planilha, valida a prévia, envia JSON e exibe dashboards, relatórios e gestão de contas. |
| [backend-java/](backend-java/README.md) | API Spring Boot. Autentica, autoriza, revalida os dados, chama o ETL e atende as consultas. |
| [analytics-python/](analytics-python/README.md) | FastAPI. Padroniza os dados, calcula indicadores, gera insights e grava os resultados. |
| [database/](database/) | Referências do modelo relacional. O Flyway aplica as migrações do ambiente integrado. |
| [docs/](docs/README.md), [evidencias/](evidencias/) e [testes/](testes/) | Diagramas, protótipos, evidências e verificação dos serviços. |

No repositório, `frontend-vue/` e `backend-java/` correspondem a `frontend/` e `backend/` no enunciado.

## 2. Arquitetura

```mermaid
flowchart LR
    XLS["Planilha comercial"] -->|"Leitura no navegador"| Vue["Vue 3 · Vercel"]
    Vue -->|"HTTPS /api · JSON · Bearer"| Java["Spring Boot · Render"]
    Java -->|"POST /etl · JSON · X-ETL-Key"| Py["FastAPI · Render"]
    Py -->|"SQLAlchemy · lotes e resultados"| DB[("Neon · PostgreSQL")]
    Java -->|"JPA · contas, carteira e telemetria"| DB
    DB -->|"Histórico e estatísticas"| Java
    Java -->|"JSON"| Vue
```

1. O Vue lê a primeira aba, mostra erros e avisos e envia as linhas aptas. O Java repete a validação antes de encaminhar os dados.
2. O Python registra o lote, normaliza os registros, gera estatísticas e insights e grava tudo na mesma base que o Java consulta.
3. O Java devolve o JSON do lote escolhido e o Vue renderiza os gráficos. O navegador só se comunica com a API Java por HTTP. O acesso ao PostgreSQL fica nos serviços de servidor.

## 3. Produção

| Camada | Endereço |
| --- | --- |
| Vue · Vercel | [Aplicação](https://insightflow-cti.vercel.app/) · [Demonstração com dados fictícios](https://insightflow-cti.vercel.app/demo) |
| Java · Render | [GET /api/health](https://insightflow-zq55.onrender.com/api/health) |
| Python · Render | A origem configurada em `ETL_BASE_URL` no Java. Rotas `/saude`, `/docs` e `/redoc` no [README do Python](analytics-python/README.md#1-stack-e-api), junto à [instância de referência dos anexos](https://cti-python.onrender.com/saude). |
| PostgreSQL · Neon | Base compartilhada. Os serviços recebem host e credenciais por variáveis de ambiente. |

O [Blueprint do Render](render.yaml) liga os dois serviços pela URL externa do FastAPI e uma chave compartilhada. Na Vercel, a raiz é `frontend-vue/` e `VITE_API_URL` recebe a origem HTTPS do Java. No Java, `CORS_ORIGINS` deve incluir a origem da Vercel. Consulte o [roteiro de publicação](docs/DEPLOY.md).

## 4. Execução local

Use Git, JDK 21, Node.js 22.12+ (ou 20.19+ na linha 20), Python 3.12+ e PostgreSQL. Os exemplos usam PowerShell. Abra um terminal por serviço a partir da raiz do clone.

### 4.1. PostgreSQL e Python

```powershell
git clone https://github.com/sqlalan/InsightFlow.git
cd InsightFlow
docker run -d --name cti-postgres -e POSTGRES_DB=ctiinsights -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 postgres:17
docker exec cti-postgres pg_isready -U postgres -d ctiinsights
```

Aguarde `accepting connections`. Se já tiver PostgreSQL, use uma base de desenvolvimento. Para Neon, use `sslmode=require` na URL JDBC e `DB_SSLMODE=require` no Python. Veja as variáveis nos guias do [Java](backend-java/README.md#4-execução-local) e do [Python](analytics-python/README.md#5-execução-local).

```powershell
cd analytics-python
Copy-Item .env.example .env
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m uvicorn api:app --port 8000
```

[GET /saude](http://localhost:8000/saude) deve retornar `{"status":"ok"}`. O Java ainda precisa aplicar as migrações antes do primeiro envio.

### 4.2. Java · porta 8080

```powershell
cd backend-java
$env:AUTH_ADMIN_EMAIL = 'admin@example.com'
$env:AUTH_ADMIN_PASSWORD = 'Troque-Esta-Senha-Local'
.\mvnw.cmd spring-boot:run
```

[GET /api/health](http://localhost:8080/api/health) deve retornar `{"status":"ok"}`. Use essas credenciais apenas no ambiente local. Se preencher `ETL_API_KEY` no Python, informe o mesmo valor em `ETL_KEY` no Java. O perfil padrão usa PostgreSQL e aplica o Flyway. O perfil `local` usa H2 em memória e serve para testar autenticação e CRUD isoladamente.

### 4.3. Vue · porta 5173

```powershell
cd frontend-vue
Copy-Item .env.example .env.development
npm.cmd ci
npm.cmd run dev
```

Abra [localhost:5173](http://localhost:5173). Em macOS/Linux, use `cp`, `.venv/bin/python`, `./mvnw` e `npm`, e defina variáveis de ambiente com `export`.

## 5. Verificar a integração

1. Entre com a conta administrativa. Para testar como consultor, solicite a conta em `/cadastro` e aprove-a em `/usuarios`.
2. Envie a [planilha fictícia da aula](analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx) em `/upload`. Revise os erros e avisos. Confirme e aguarde o resumo com o ID do lote.
3. Selecione o lote em `/dashboard` e confira gráficos e insights. Em `/relatorios`, confira o histórico e exporte a carteira em CSV.
4. Consulte os READMEs de cada camada para compilar e executar seus testes. Use [testes/testar_tudo.py](testes/testar_tudo.py) para verificar os serviços em execução.

## Confidencialidade

Use dados fictícios para testes e evidências. Planilhas comerciais reais e credenciais ficam fora do Git. A planilha fictícia da aula é a referência de formato.

## Responsabilidades da equipe

| Integrante | Responsabilidade | Evidência no repositório |
| ---------- | ---------------- | ------------------------ |
| **Alan Muterle da Silva** | Consolidação da entrega, repositório e cadastro na SAGA. Publicação nos serviços gratuitos | histórico do Git, `README.md`, `docs/DEPLOY.md`, `testes/testar_tudo.py`, `frontend-vue/vercel.json` |
| **Raphael Reche** | Levantamento da problemática junto à CTI: uso atual da planilha, evidências de inconsistência e consequências. Confidencialidade dos dados e LGPD | seção [Confidencialidade](#confidencialidade), `analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx` |
| **Rogerio Bertolino** | Formulação e teste das hipóteses. Rotinas de tratamento e análise estatística dos dados | `analytics-python/limpeza.py`, `analytics-python/analise.py`, `analytics-python/insights.py`, `analytics-python/graficos.py`, `analytics-python/tests/test_limpeza.py` |
| **Maycol Ticona** | Modelagem das classes do domínio e diagrama. Implementação da API e do banco | `docs/diagrama/diagrama-classes.png`, `backend-java/src/main/java/br/senai/ctiinsights/domain/`, `database/schema.sql`, `backend-java/src/test/java/` |
| **Yasmin Bertolino** | Fluxo do usuário e protótipos das telas. Interface em Vue e gráficos do dashboard | `docs/prototipos/`, `frontend-vue/src/views/`, `frontend-vue/src/components/` |

A [tag da Sprint 2](https://github.com/sqlalan/InsightFlow/tree/sprint-2) preserva a entrega anterior.
