# InsightFlow CTI

**Projeto Integrador II — SENAI "Roberto Mange"**
Tecnologia em Análise e Desenvolvimento de Sistemas · Módulo F1 · 2º semestre
Demanda 2026/01 1.32 02 — *Tratamento e Análise de Dados Comerciais para Geração
de Insights Estratégicos*
Empresa parceira: **Provedor CTI — Cti Comunicação de Dados e Tecnologia LTDA**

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

## Arquitetura

```mermaid
flowchart LR
  A["Planilha XLSX, XLS ou CSV"] --> V["Vue 3 / Pinia"]
  V -->|"Validação JSON e envio XLSX"| J["Spring Boot / JPA"]
  J -->|"Script local ou HTTP /etl/{formato}"| P["Python / Pandas / FastAPI"]
  P -->|"Clientes, indicadores e insights"| J
  J -->|"Carteira e histórico por lote"| D["H2 local ou PostgreSQL"]
```

O Vue lê a planilha, mostra os dados para revisão, envia as linhas selecionadas ao Java para validação e monta o XLSX do upload. O Spring Boot autentica, valida o arquivo com Apache POI e aciona a análise. O Java grava a carteira e a cópia histórica do lote. O painel consulta a carteira atual ou os dados daquele envio, que permanecem estáveis após edições na carteira.

| Camada | Tecnologia | Documentação |
| --- | --- | --- |
| Interface | Vue 3, Vite, Pinia, Tailwind e Chart.js | [Frontend](frontend-vue/README.md) |
| API | JDK 21, Spring Boot 3.4.2, Spring Security, JPA e Flyway | [Backend](backend-java/README.md) |
| Análise | Python, Pandas, SciPy, Matplotlib e FastAPI | [Analytics](analytics-python/README.md) |
| Persistência | H2 em memória no perfil `local`. PostgreSQL no perfil padrão | [Banco de dados](database/README.md) |

## Executar no Windows

Use JDK 21, Node.js compatível com Vite 8 e Python 3. A partir da raiz do repositório, prepare o módulo de análise:

```powershell
Set-Location analytics-python
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
Set-Location ..
```

No terminal da API, a partir da raiz:

```powershell
$env:PYTHON_BIN = (Resolve-Path analytics-python/.venv/Scripts/python.exe).Path
$env:AUTH_ADMIN_EMAIL = 'admin@exemplo.com'
$cred = Get-Credential -UserName $env:AUTH_ADMIN_EMAIL -Message 'Defina uma senha local com pelo menos 8 caracteres'
$env:AUTH_ADMIN_PASSWORD = $cred.GetNetworkCredential().Password
Set-Location backend-java
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local'
```

A [saúde do Spring Boot](http://localhost:8080/api/health) deve retornar `{"status":"UP"}`. O H2 inicia vazio e dura até a API ser encerrada. Para usar FastAPI via HTTP, inicie o serviço conforme o [README do Python](analytics-python/README.md#serviço-fastapi) e defina `ETL_BASE_URL=http://127.0.0.1:8000` e a mesma `ETL_API_KEY` antes de iniciar o Java. Para persistir dados no PostgreSQL, use o perfil padrão com as [variáveis do banco](database/README.md#configuração-e-execução).

Em outro terminal, a partir da raiz:

```powershell
Set-Location frontend-vue
npm.cmd ci
Copy-Item .env.example .env.development
npm.cmd run dev
```

No [Vue local](http://localhost:5173), entre com o administrador criado pelo Spring. Envie [a planilha fictícia](analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx), selecione o novo lote no Dashboard e veja os contratos, a qualidade do envio e o CSV em Relatórios. Consultores solicitam conta em `/cadastro`. O administrador gerencia essas solicitações em `/usuarios`.

## Testes

Execute cada linha na pasta da camada correspondente, após instalar as dependências:

```powershell
# analytics-python
.\.venv\Scripts\python.exe -m unittest discover -s tests -v

# backend-java
$env:INSIGHTFLOW_PYTHON_TEST = (Resolve-Path ../analytics-python/.venv/Scripts/python.exe).Path
.\mvnw.cmd test

# frontend-vue
npm.cmd run build
```

O relatório traz os comandos para repetir o teste de integração via FastAPI, os resultados das suítes e as verificações previstas de navegador e PostgreSQL. [Relatório Reche](docs/RELATORIO_RECHE.md).

## Modelo de planilha

O modelo usa `codigo_cliente`, `nome_cliente`, `consultor`, `segmento`, `nivel_cliente`, `faturamento_anual`, `servicos_contratados`, `data_contratacao`, `cidade` e `uf`. O Vue mantém os sinônimos em [`uploadStore.js`](frontend-vue/src/stores/uploadStore.js), o Java em `PlanilhaService` e o Python em [`limpeza.py`](analytics-python/limpeza.py).
---

## Responsabilidades da equipe

| Integrante | Responsabilidade | Evidência no repositório |
| ---------- | ---------------- | ------------------------ |
| **Alan Muterle da Silva** | Consolidação da entrega, repositório e cadastro na SAGA. Publicação nos serviços gratuitos | histórico do Git, `README.md`, `render.yaml`, `frontend-vue/vercel.json` |
| **Raphael Reche** | Levantamento da problemática junto à CTI: uso atual da planilha, evidências de inconsistência e consequências. Confidencialidade dos dados e LGPD | seção [O problema](#o-problema), seção [Confidencialidade](#confidencialidade), `analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx` |
| **Rogerio Bertolino** | Formulação e teste das hipóteses. Rotinas de tratamento e análise estatística dos dados | `analytics-python/limpeza.py`, `analytics-python/analise.py`, `analytics-python/insights.py`, `analytics-python/graficos.py`, `analytics-python/tests/test_limpeza.py` |
| **Maycol Ticona** | Modelagem das classes do domínio e diagrama. Implementação da API e do banco | `docs/diagrama/diagrama-classes.png`, `backend-java/src/main/java/br/senai/ctiinsights/domain/`, `database/schema.sql`, `backend-java/src/test/java/` |
| **Yasmin Bertolino** | Fluxo do usuário e protótipos das telas. Interface em Vue e gráficos do dashboard | `docs/prototipos/`, `frontend-vue/src/views/`, `frontend-vue/src/components/` |

| Item | Onde está |
| ---- | --------- |
| Repositório | https://github.com/sqlalan/InsightFlow |
| Branch documentada | `raphael-insightflow` |
| Pasta do diagrama | `docs/diagrama/` — arquivo `diagrama-classes.png` |
| Pasta dos protótipos | `docs/prototipos/` — 9 telas em `.png` (ver [`docs/README.md`](docs/README.md)) |

---

## O papel de cada disciplina

| UC | O que entrega | Onde está |
| -- | ------------- | --------- |
| **Frameworks Front-end** | telas de upload, dashboard e relatórios, 4 gráficos, Pinia, layout responsivo, consumo da API com tratamento de erro | `frontend-vue/` |
| **Desenvolvimento Back-end** | modelo de classes, CRUD REST, exceções customizadas, integração HTTP com o FastAPI, CORS | `backend-java/` |
| **Ciência de Dados** | padronização da planilha, estatística descritiva, testes de hipótese, correlação, 6 gráficos, lista de insights | `analytics-python/` |
| **Automação Industrial** | integração entre sistemas, dashboards como painel de monitoramento, histórico de processamento | `backend-java/` (`TelemetriaService`), `frontend-vue/` (Relatórios) |
| **Computação em Nuvem** | publicação em Vercel + Render + PostgreSQL no Neon, variáveis de ambiente, HTTPS, monitoramento | `render.yaml`, `frontend-vue/vercel.json`, `backend-java/Dockerfile` |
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

O [Blueprint do Render](render.yaml) define serviços separados para Spring Boot (Docker, pasta `backend-java`, saúde em `/api/health`) e FastAPI (Python, pasta `analytics-python`, saúde em `/saude`). A chave gerada para o FastAPI é compartilhada com o Java. O banco PostgreSQL do Blueprint é `bancoInsigth` no Neon. A configuração da Vercel faz o build da pasta `frontend-vue` e encaminha rotas do Vue para `index.html`. [Vercel](frontend-vue/vercel.json).

Configure `VITE_API_URL` com a origem HTTPS do Spring Boot e `CORS_ORIGINS` com a origem HTTPS da interface. Preencha as credenciais do banco e do administrador nas variáveis privadas do Render. O [exemplo do frontend](frontend-vue/.env.example) aponta para [a saúde da API Java no Render](https://insightflow-zq55.onrender.com/api/health). A revisão executou os testes em ambiente local.

## Confidencialidade

A planilha real da CTI **não é versionada**. O `.gitignore` bloqueia `*.xlsx`,
`*.xls` e `*.csv`, e todo o desenvolvimento usa a planilha modelo da aula
(`analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx`), com dados
fictícios — é o único `.xlsx` liberado no `.gitignore`.

## Pendências conhecidas

- Consultores pedem conta em `/cadastro` e o administrador (definido por
  ambiente) aprova ou bloqueia em `/usuarios`. As sessões ficam em memória e são
  invalidadas ao reiniciar a API. Recuperação de senha, SSO e autenticação em
  dois fatores ainda não estão implementados.
- Links de "Esqueci minha senha", termos e privacidade apontam para `#`.

O roteiro completo para Windows, com exemplos de chamadas e explicação das
camadas, está em [backend-java/EXECUCAO_E_ARQUITETURA.md](backend-java/EXECUCAO_E_ARQUITETURA.md).
