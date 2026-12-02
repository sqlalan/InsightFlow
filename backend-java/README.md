# InsightFlow CTI · Back-end Java

API REST do projeto. Autentica e autoriza, revalida as linhas enviadas pelo Vue, chama o Python e consulta o PostgreSQL para alimentar o dashboard. Produção no Render: [GET /api/health](https://insightflow-zq55.onrender.com/api/health).

## 1. Stack e segurança

- Java 21 e Spring Boot **3.4.2**, conforme o [pom.xml](pom.xml).
- Spring Web, Spring Security, Spring Data JPA/Hibernate, Bean Validation, JDBC PostgreSQL e Flyway. H2 nos perfis de desenvolvimento isolado e testes.
- O `AuthService` protege senhas com BCrypt e gera tokens Bearer opacos com expiração. As sessões ficam em memória e expiram também ao reiniciar a API. O exemplo da atividade descreve Spring Boot 3.5 e JJWT. A implementação desta versão usa o mecanismo de sessão acima.

Novos consultores são cadastrados como `PENDENTE`. Um administrador pode definir `ATIVO` ou `BLOQUEADO`. `SecurityConfig` lê `Authorization: Bearer <token>`, exige sessão nas rotas protegidas e exige o perfil `ADMIN` nas rotas de gestão de contas.

## 2. Fluxo e persistência

```mermaid
flowchart LR
    V["Vue · JSON"] --> S["Spring Security"]
    S --> C["UploadController · Bean Validation"]
    C --> U["UploadService"]
    U --> R["ClienteValidacaoService"]
    U --> P["PythonEtlService"]
    P -->|"POST /etl · X-ETL-Key"| E["FastAPI"]
    E -->|"Lotes e estatísticas"| B[("PostgreSQL")]
    U -->|"Telemetria"| B
    B -->|"Estatísticas via JPA"| D["DashboardService"]
    D --> V
```

A regra *never trust the client* é aplicada em `POST /api/clientes/validar` e novamente em `POST /api/uploads/validadas`. `LoteRequest` recebe `arquivoNome`, `recebidas`, `invalidas` e `linhas`. As anotações de Bean Validation conferem o pedido e cada item da lista. `ClienteValidacaoService` verifica códigos e padroniza registros. `UploadService` chama o ETL com as linhas preparadas e devolve HTTP `200` com ID do lote e contagens.

O Python grava os resultados analíticos da importação, incluindo contratos, insights e estatísticas. O Java grava `Usuario` e telemetria, além de persistir alterações manuais feitas pelas rotas de carteira. O Java consulta o JSON de estatísticas do lote persistido pelo Python.

## 3. Pacotes e mapa de classes

Os pacotes estão em [src/main/java/br/senai/ctiinsights/](src/main/java/br/senai/ctiinsights/).

| Pacote | Classes e responsabilidades |
| --- | --- |
| `controller` | `AuthController` e `UsuarioController` cuidam de acesso e contas. `ClienteValidacaoController`, `UploadController`, `ClienteController`, `DashboardController` e `HealthController` expõem as demais operações. |
| `service` | `AuthService` e `UsuarioService` tratam contas. `ClienteValidacaoService` valida linhas. `UploadService` coordena o envio, `PythonEtlService` chama o FastAPI e `TelemetriaService` registra o retorno. `DashboardService` e `ClienteService` atendem consultas e manutenção de carteira. |
| `repository` | Interfaces Spring Data, como `UsuarioRepository`, `ClienteRepository`, `UploadLoteRepository` e `EstatisticaLoteRepository`. |
| `domain` | Modelo JPA, chamado de `model` no enunciado. Inclui `Usuario`, `Cliente`, `Consultor`, `Contrato`, `UploadLote` e `EstatisticaLote`. |
| `dto` | Contratos com `record`, como `ClienteDTO`, `LoteRequest`, `UploadResponse` e `DashboardResponse`. |
| `config` | `SecurityConfig` define autenticação e autorização. `CorsConfig` define as origens permitidas. |
| `exception` | `GlobalExceptionHandler` converte exceções da aplicação em respostas HTTP. `ApiError` representa o formato padrão. A própria cadeia de segurança responde pelos `401` e `403` das rotas protegidas. |

Controllers e serviços recebem dependências por construtor. Por exemplo, `UploadService` recebe a validação, o cliente Python e a telemetria. Dessa forma, os testes podem simular o ETL.

## 4. Execução local

Inicie PostgreSQL e Python pela [ordem do README geral](../README.md#4-execução-local). Em `backend-java`, com JDK 21:

```powershell
$env:AUTH_ADMIN_EMAIL = 'admin@example.com'
$env:AUTH_ADMIN_PASSWORD = 'Troque-Esta-Senha-Local'
.\mvnw.cmd spring-boot:run
```

Em macOS/Linux, use `export` e `./mvnw spring-boot:run`. O perfil padrão usa `localhost:5432/ctiinsights`, usuário e senha `postgres`. Ao iniciar, o Flyway aplica as [migrações versionadas](src/main/resources/db/migration/) e o Hibernate verifica o esquema.

| Variável | Uso |
| --- | --- |
| `DB_URL` | URL JDBC. No Neon, use `jdbc:postgresql://HOST/ctiinsights?sslmode=require`, ajustando a base. |
| `DB_USER`, `DB_PASSWORD` | Credenciais do PostgreSQL. `DB_USERNAME` é alias de `DB_USER`. |
| `DB_MIGRATION_URL` | URL JDBC direta do Flyway quando a aplicação usa o endpoint com pool. Há opções `DB_MIGRATION_USERNAME` e `DB_MIGRATION_PASSWORD`. |
| `AUTH_ADMIN_EMAIL`, `AUTH_ADMIN_PASSWORD` | Criam a conta administrativa ao iniciar. `ADMIN_EMAIL` e `ADMIN_PASSWORD` têm precedência se também definidos. |
| `ETL_URL` ou `ETL_BASE_URL` | Rota completa do ETL (padrão `http://localhost:8000/etl`) ou somente a origem do FastAPI. |
| `ETL_KEY` ou `ETL_API_KEY` | Mesmo valor de `ETL_API_KEY` no Python. |
| `CORS_ORIGINS` | Origens separadas por vírgula. O padrão autoriza `localhost` nas portas `5173`, `5174` e `4173`. |
| `PORT` | Porta HTTP. Padrão `8080`. |

Use `.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local'` para testar autenticação e CRUD com H2 em memória. Para o fluxo completo, use a mesma base PostgreSQL no Java e no Python.

## 5. Endpoints e testes

| Método e rota | Acesso | Efeito |
| --- | --- | --- |
| `GET /api/health` | Público | Retorna `{"status":"ok"}`. |
| `POST /api/auth/login`, `POST /api/auth/cadastro` | Público | Abre sessão ou solicita conta. |
| `GET /api/auth/me`, `POST /api/auth/logout` | Autenticado | Consulta ou encerra a sessão. |
| `GET /api/usuarios`, `PATCH /api/usuarios/{id}/status` | Administrador | Lista contas e altera o status. |
| `GET /api/clientes`, `POST /api/clientes` | Autenticado | Lista clientes ou cria registro. |
| `GET`, `PUT`, `DELETE` em `/api/clientes/{id}` | Autenticado | Consulta, altera ou remove registro. |
| `PATCH /api/clientes/{id}/nivel` | Autenticado | Reclassifica o cliente. |
| `POST /api/clientes/validar` | Autenticado | Confere e padroniza as linhas. |
| `POST /api/uploads/validadas` | Autenticado | Valida e processa o lote via FastAPI. |
| `GET /api/dashboard?loteId={id}`, `GET /api/dashboard/lotes` | Autenticado | Consulta um lote ou lista os recentes. Sem ID, o dashboard consulta o último processado. |
| `GET /api/indicadores`, `GET /api/insights`, `GET /api/telemetria` | Autenticado | Consulta indicadores, insights e histórico operacional. |

Execute `.\mvnw.cmd test` (ou `./mvnw test`). Com o servidor ligado, `Invoke-RestMethod http://localhost:8080/api/health` deve retornar `ok`. Dashboard sem sessão recebe `401` e um consultor que tentar acessar `/api/usuarios` recebe `403`. Se a chamada ao Python falhar durante o envio, o Java responde `503`.
