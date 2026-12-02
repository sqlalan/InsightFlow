# backend-java — API Spring Boot

API REST do InsightFlow CTI: recebe a planilha, valida, aciona o
FastAPI de tratamento, grava no PostgreSQL e serve os dados do dashboard.

## Execução local e configuração

Use JDK 21 e execute os comandos a partir de `backend-java`. O perfil `local` usa H2 em memória, cria a estrutura com Hibernate e desativa o Flyway. Prepare o [ambiente virtual do Python](../analytics-python/README.md#ambiente-e-linha-de-comando) antes de importar uma planilha.

```powershell
$env:PYTHON_BIN = (Resolve-Path ../analytics-python/.venv/Scripts/python.exe).Path
$env:AUTH_ADMIN_EMAIL = 'admin@exemplo.com'
$cred = Get-Credential -UserName $env:AUTH_ADMIN_EMAIL -Message 'Defina a senha administrativa local'
$env:AUTH_ADMIN_PASSWORD = $cred.GetNetworkCredential().Password
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local'
```

O Spring deve iniciar em `http://localhost:8080`. No Linux/macOS, use `./mvnw` e defina as variáveis equivalentes com `export`. Com Maven instalado, `mvn` também funciona.

O `AnaliseService` executa `analise.py` quando `ETL_BASE_URL` está vazia. Para testar o modo HTTP, inicie o [FastAPI](../analytics-python/README.md#serviço-fastapi), aponte `ETL_BASE_URL` para sua origem e informe `ETL_API_KEY` com a mesma chave. A imagem Docker exige o modo HTTP. O build a partir da raiz é `docker build -t cti-insights-api ./backend-java`.

### Banco PostgreSQL no Neon

O [Blueprint do Render](../render.yaml) aponta para o banco `bancoInsigth`.
No Render, preencha `DB_USERNAME` e `DB_PASSWORD` nas variáveis do serviço.
Para rodar a API localmente com o Neon, configure as mesmas variáveis no terminal e
execute `.\mvnw.cmd spring-boot:run` no PowerShell, sem o perfil `local`.

```text
DB_URL=jdbc:postgresql://<host-pooler>:5432/bancoInsigth?sslmode=require&channelBinding=require
DB_MIGRATION_URL=jdbc:postgresql://<host-direto>:5432/bancoInsigth?sslmode=require&channelBinding=require
DB_USERNAME=<usuario>
DB_PASSWORD=<senha>
```

O Flyway aplica as [migrações versionadas](src/main/resources/db/migration/)
pelo endpoint direto ao iniciar a API. O Hibernate valida as tabelas e a API usa
o pooler nas consultas. Mantenha as credenciais nas variáveis privadas do ambiente.

Quando `ETL_BASE_URL` estiver vazia e a API rodar fora da imagem Docker, o
`AnaliseService` executa o script local. Use `PYTHON_BIN` para apontar para uma
instalação do Python ou um ambiente virtual específico.

## Variáveis de ambiente

| Variável | Padrão | Para que serve |
| -------- | ------ | -------------- |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | PostgreSQL local | conexão da API ao PostgreSQL |
| `DB_MIGRATION_URL` | `DB_URL` | conexão direta para as migrações Flyway |
| `DB_MIGRATION_USERNAME` / `DB_MIGRATION_PASSWORD` | mesmas da API | credenciais do Flyway, quando forem diferentes |
| `CORS_ORIGINS` | localhost nas portas 5173, 5174 e 4173 no perfil padrão. No perfil local, 5173 e 4173 | origens permitidas (Vercel em produção) |
| `ETL_BASE_URL` | vazio | URL HTTP ou HTTPS do serviço FastAPI |
| `ETL_API_KEY` | vazio | chave privada compartilhada com o FastAPI |
| `ANALYTICS_REQUIRE_ETL` | `false` fora do Docker | exige a URL e a chave do FastAPI na inicialização |
| `ANALYTICS_TIMEOUT_SECONDS` | `120` | tempo de espera da análise, em segundos |
| `PYTHON_BIN` | detectado | forca um interpretador Python especifico |
| `ANALYTICS_DIR` | `../analytics-python` | pasta do módulo de Ciência de Dados |
| `UPLOAD_DIR` | `uploads` | onde as planilhas recebidas são gravadas |
| `PORT` | `8080` | porta HTTP (o Render define automaticamente) |
| `AUTH_ADMIN_EMAIL` | vazio | e-mail da conta administrativa, criada ao iniciar a API; vazio = ninguém aprova contas novas |
| `AUTH_ADMIN_PASSWORD` | vazio | senha administrativa de pelo menos 8 caracteres |

## Endpoints

| Método | Rota | Resposta |
| ------ | ---- | -------- |
| `GET` | `/api/health` | 200 — verificação pública de disponibilidade HTTP |
| `POST` | `/api/auth/cadastro` | 201 — pedido de conta, nasce `PENDENTE` / 409 se o e-mail já existe |
| `POST` | `/api/auth/login` | 200 — token, e-mail, nome, perfil e validade / 401 / 403 se pendente ou bloqueada |
| `GET` | `/api/auth/me` | 200 — e-mail da sessão / 401 |
| `POST` | `/api/auth/logout` | 204 — revoga o token / 401 |
| `POST` | `/api/clientes/validar` | 200 com linhas validadas, sem gravação. 400 para entrada inválida. |
| `POST` | `/api/planilhas` | 200 — resumo do processamento, primeiros insights e `loteId` |
| `GET` | `/api/clientes?segmento=` | 200 — lista da carteira |
| `GET` | `/api/clientes/{id}` | 200 / 404 |
| `POST` | `/api/clientes` | 201 + `Location` / 409 se código repetido |
| `PUT` | `/api/clientes/{id}` | 200 — substitui os dados do cliente |
| `PATCH` | `/api/clientes/{id}/nivel` | 200 — reclassifica A/B/C |
| `DELETE` | `/api/clientes/{id}` | 204 |
| `GET` | `/api/indicadores` | 200 — números e séries do dashboard |
| `GET` | `/api/insights` | 200 — insights com o texto de `gerarResumo()` |
| `GET` | `/api/telemetria` | 200 — últimos 20 eventos de processamento |
| `GET` | `/api/dashboard/lotes` | 200 — resumos dos envios concluídos, mais recentes primeiro |
| `GET` | `/api/dashboard/lotes/{id}` | 200 — clientes, contratos, indicadores, insights e qualidade daquele envio / 404 |
| `GET` | `/api/usuarios` | 200 — todas as contas, mais recentes primeiro (só `ADMIN`) |
| `PATCH` | `/api/usuarios/{id}/status` | 200 — `ATIVO` aprova/desbloqueia, `BLOQUEADO` recusa/bloqueia (só `ADMIN`) |

## Upload e autenticação

O upload aceita os campos opcionais `arquivoOriginal` e `linhasForaDoEnvio`.
O Vue os envia para identificar o arquivo antes da conversão e informar quantas
linhas ficaram de fora na revisão. O lote é gravado na mesma transação que a
importação e conserva os dados daquele envio mesmo após alterações na carteira.

Exceto saúde, cadastro e login, todas as rotas exigem `Authorization: Bearer <token>`.
O login recebe `{ "email": "...", "password": "...", "remember": false }`.
Sessões duram 8 horas ou 7 dias com `remember: true`, e desaparecem ao reiniciar
a API. O navegador usa sessionStorage ou localStorage conforme essa opção.

Contas: qualquer pessoa pede uma conta em `/api/auth/cadastro`, mas ela nasce
`CONSULTOR` + `PENDENTE` e o login responde 403 até o administrador aprovar.
O consultor aprovado acessa tudo, menos `/api/usuarios`. Bloquear uma conta
derruba as sessões abertas dela; o admin pode desbloquear depois. A conta do
admin não pode ser bloqueada. Não inclui SSO nem recuperação de senha. Use
HTTPS na publicação.

Veja [EXECUCAO_E_ARQUITETURA.md](EXECUCAO_E_ARQUITETURA.md) para os comandos em
PowerShell, exemplos de CRUD e explicação passo a passo.

## Respostas de erro

As exceções de domínio passam pelo `GlobalExceptionHandler` e chegam ao Front-end com mensagem
legível, nunca como stack trace:

| Exceção | HTTP | Quando acontece |
| ------- | ---- | --------------- |
| `ExcelInvalidoException` | 400 | arquivo fora do formato, vazio ou ilegível |
| `ColunaObrigatoriaException` | 422 | falta coluna esperada (a lista vai em `detalhes`) |
| `ClienteDuplicadoException` | 409 | código CTI já cadastrado |
| `RecursoNaoEncontradoException` | 404 | id inexistente |
| `AnaliseException` | 503 | o script Python falhou ou estourou o tempo |

## Testes

```powershell
$env:INSIGHTFLOW_PYTHON_TEST = (Resolve-Path ../analytics-python/.venv/Scripts/python.exe).Path
.\mvnw.cmd test
```

A suíte usa H2 e cobre regras de faturamento, planilhas, validação, autenticação, CRUD e importação. A variável ativa três casos que dependem do Python. Para repetir o cenário de upload via HTTP, mantenha o FastAPI iniciado, preserve `INSIGHTFLOW_PYTHON_TEST` e configure:

```powershell
$env:INSIGHTFLOW_ETL_TEST_URL = 'http://127.0.0.1:8000'
$env:INSIGHTFLOW_ETL_TEST_KEY = Read-Host 'Chave definida no FastAPI local'
.\mvnw.cmd '-Dtest=UploadIntegrationTest' test
```

O teste verifica o upload, a reimportação sem duplicar clientes ou contratos e a preservação do histórico após editar a carteira. [Resultados observados](../docs/RELATORIO_RECHE.md).

## Estrutura

```
src/main/java/br/senai/ctiinsights/
├── config/       CorsConfig, AnalyticsProperties
├── controller/   ClienteController, UploadController, DashboardController
├── domain/       Cliente, Consultor, Servico, Contrato, Insight (+3 subtipos), Telemetria
├── dto/          contratos de entrada e saída da API
├── exception/    exceções próprias + @RestControllerAdvice
├── repository/   Spring Data JPA
└── service/      ClienteService, PlanilhaService, AnaliseService, ImportacaoService,
                  DashboardService, TelemetriaService
```

## Conceitos de POO no modelo

| Conceito | Onde aparece |
| -------- | ------------ |
| Abstração | `Cliente.calcularFaixaFaturamento()` esconde os cortes de faixa |
| Encapsulamento | atributos privados com getters/setters em todas as entidades |
| Herança | `InsightSegmento`, `InsightFaturamento` e `InsightServico` estendem `Insight` |
| Polimorfismo | `gerarResumo()` é reescrito em cada subtipo de `Insight` |
| Relacionamentos | Consultor 1–N Cliente; Cliente 1–N Contrato; Contrato N–1 Servico; Cliente 1–N Insight |
