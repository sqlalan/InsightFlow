# backend-java — API Spring Boot

API REST do InsightFlow CTI: recebe a planilha, valida, aciona o
FastAPI de tratamento, grava no PostgreSQL e serve os dados do dashboard.

## Rodando local

Use **JDK 21 ou superior**. Para importar planilhas, instale também as dependências de
[analytics-python](../analytics-python/README.md). O wrapper `mvnw` baixa o Maven na primeira execução.

```bash
# banco H2 em memória
export AUTH_ADMIN_EMAIL="admin@exemplo.com"
export AUTH_ADMIN_PASSWORD="<sua senha com pelo menos 8 caracteres>"
./mvnw spring-boot:run -Dspring-boot.run.profiles=local

```

No Windows (PowerShell/cmd), troque `./mvnw` por `mvnw.cmd`.

Para testar a integração HTTP, suba o [FastAPI local](../analytics-python/README.md#api-fastapi)
e defina `ETL_BASE_URL=http://127.0.0.1:8000` e a mesma `ETL_API_KEY` no terminal do Java.
A imagem Docker exige essas variáveis. Execute o build a partir da raiz do repositório
com `docker build -t cti-insights-api ./backend-java`.

Para executar o teste de upload pelo FastAPI, defina `INSIGHTFLOW_ETL_TEST_URL`
e `INSIGHTFLOW_ETL_TEST_KEY` com a URL e a chave da API local. Mantenha
`INSIGHTFLOW_PYTHON_TEST` apontando para o executável do ambiente virtual e
execute `mvn test`.

### Banco PostgreSQL no Neon

O [Blueprint do Render](../render.yaml) aponta para o banco `bancoInsigth`.
No Render, preencha `DB_USERNAME` e `DB_PASSWORD` nas variáveis do serviço.
Para rodar a API localmente com o Neon, configure as mesmas variáveis no terminal e
execute `./mvnw.cmd spring-boot:run` no PowerShell, sem o perfil `local`.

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
| `CORS_ORIGINS` | `http://localhost:5173,http://localhost:4173` | domínios liberados (Vercel em produção) |
| `ETL_BASE_URL` | vazio | URL HTTP ou HTTPS do serviço FastAPI |
| `ETL_API_KEY` | vazio | chave privada compartilhada com o FastAPI |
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

## Exceções tratadas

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

Todas passam pelo `GlobalExceptionHandler` e chegam ao Front-end com mensagem
legível, nunca como stack trace:

| Exceção | HTTP | Quando acontece |
| ------- | ---- | --------------- |
| `ExcelInvalidoException` | 400 | arquivo fora do formato, vazio ou ilegível |
| `ColunaObrigatoriaException` | 422 | falta coluna esperada (a lista vai em `detalhes`) |
| `ClienteDuplicadoException` | 409 | código CTI já cadastrado |
| `RecursoNaoEncontradoException` | 404 | id inexistente |
| `AnaliseException` | 503 | o script Python falhou ou estourou o tempo |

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
