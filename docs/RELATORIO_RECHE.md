# Apresentação e testes do InsightFlow CTI

Projeto Integrador II do SENAI Roberto Mange — Análise e Desenvolvimento de Sistemas

Raphael Gouvêa Reche — RA 26164063

02/12/2026

## 1 Projeto e serviços

O InsightFlow CTI transforma planilhas comerciais em uma carteira consultável e guarda os indicadores de cada importação. Revisei o código da branch `raphael-insightflow`, na revisão `76ba74d`, e usei a planilha fictícia da aula nos testes.

### Código e arquitetura

O Vue lê XLSX, XLS e CSV e permite revisar as linhas. O Spring Boot recebe a seleção em `POST /api/clientes/validar` e recebe o XLSX de revisão em `POST /api/planilhas`. O Java valida o arquivo e aciona o script Python local ou o FastAPI por HTTP.

O Python padroniza os valores e devolve clientes, indicadores e insights. O Spring grava a carteira e o histórico por lote. Dashboard e Relatórios consultam o Java. O perfil local usa H2 em memória. O perfil padrão usa PostgreSQL com migrações Flyway.

[Repositório no GitHub](https://github.com/sqlalan/InsightFlow) · [Branch revisada](https://github.com/sqlalan/InsightFlow/tree/raphael-insightflow)

### Acesso aos serviços

[Vue local](http://localhost:5173) · [Saúde do Java local](http://localhost:8080/api/health) · [Saúde do FastAPI local](http://127.0.0.1:8000/saude) · [Swagger local](http://127.0.0.1:8000/docs)

A configuração prevê frontend na Vercel, Java e FastAPI em serviços separados do Render e PostgreSQL no Neon. As URLs locais dependem da inicialização de cada serviço. A URL do Java no Render consta no exemplo de configuração do frontend e sua disponibilidade ficou sem confirmação.

[Saúde do Java indicada no projeto](https://insightflow-zq55.onrender.com/api/health) · [Blueprint do Render](https://github.com/sqlalan/InsightFlow/blob/raphael-insightflow/render.yaml)

## 2 Preparação do terminal

### Python e dependências

No PowerShell, a partir da raiz `InsightFlow`:

```powershell
Set-Location analytics-python
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
```

### Spring Boot com H2

Em um segundo terminal, a partir da raiz:

```powershell
$env:PYTHON_BIN = (Resolve-Path analytics-python/.venv/Scripts/python.exe).Path
$env:AUTH_ADMIN_EMAIL = 'admin@exemplo.com'
$cred = Get-Credential -UserName $env:AUTH_ADMIN_EMAIL -Message 'Senha local'
$env:AUTH_ADMIN_PASSWORD = $cred.GetNetworkCredential().Password
Set-Location backend-java
.\mvnw.cmd spring-boot:run '-Dspring-boot.run.profiles=local'
```

Use uma senha com pelo menos 8 caracteres e até 72 bytes em UTF-8. Para fazer o Spring chamar o FastAPI, inicie o Python conforme o Teste 04 e defina `ETL_BASE_URL=http://127.0.0.1:8000` e a mesma `ETL_API_KEY` no terminal do Java antes de subir a API.

### Frontend

Em outro terminal, a partir da raiz:

```powershell
Set-Location frontend-vue
npm.cmd ci
Copy-Item .env.example .env.development
npm.cmd run dev
```

`VITE_API_URL` aponta para a origem do Java, sem `/api` no final. O endereço padrão é `http://localhost:8080`. A amostra usada no roteiro fica em `analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx`.

## 3 Testes de sucesso

### Teste 01 — Suíte Java com H2 e script Python

Execute em `backend-java` com JDK 21.

```powershell
$env:INSIGHTFLOW_PYTHON_TEST = (Resolve-Path ../analytics-python/.venv/Scripts/python.exe).Path
.\mvnw.cmd test
```

**Esperado.** A suíte verifica autenticação, CRUD, regras de faturamento, validação, importação e histórico. O reenvio atualiza os clientes existentes sem repetir os contratos.

**Observado.** Com Maven instalado e dependências em cache, `mvn.cmd -o test` passou nos 18 testes, com zero falhas, erros ou casos ignorados. Incluiu importação, reimportação, preservação do lote após editar a carteira, isolamento das saídas do Python e interrupção por tempo limite.

### Teste 02 — Tratamento de dados em Python

Execute em `analytics-python`.

```powershell
.\.venv\Scripts\python.exe -m unittest discover -s tests -v
```

**Esperado.** A suíte valida os cabeçalhos, os valores padronizados e a regra que mantém o último registro de um código repetido.

**Observado.** Os 6 testes passaram no ambiente virtual. O interpretador global falhou na importação de `pandas`.

### Teste 03 — Análise da planilha fictícia pela linha de comando

Execute em `analytics-python`.

```powershell
$planilha = 'exemplos/CTI_Insights_modelo_upload_aula.xlsx'
$saida = Join-Path $env:TEMP ('insightflow-' + [guid]::NewGuid())
.\.venv\Scripts\python.exe analise.py --entrada $planilha --saida $saida
```

**Esperado.** A análise grava três arquivos JSON, um CSV e seis gráficos PNG.

**Observado.** Das 36 linhas, 35 seguiram para a análise após a remoção de um código repetido. A execução produziu 8 insights e 6 gráficos, além dos três JSONs e do CSV.

### Teste 04 — Saúde e análise via FastAPI

Em `analytics-python`, inicie o serviço em um terminal:

```powershell
$env:ETL_API_KEY = 'chave-apenas-para-teste-local'
.\.venv\Scripts\python.exe -m uvicorn api:app --host 127.0.0.1 --port 8000
```

Em outro terminal, também em `analytics-python`:

```powershell
$py = 'http://127.0.0.1:8000'
$planilha = 'exemplos/CTI_Insights_modelo_upload_aula.xlsx'
$chave = @{ 'X-ETL-Key' = 'chave-apenas-para-teste-local' }
(Invoke-WebRequest "$py/saude" -UseBasicParsing).StatusCode
$r = Invoke-WebRequest "$py/etl/xlsx" -Method Post -InFile $planilha `
  -Headers $chave -ContentType 'application/octet-stream' -UseBasicParsing
$r.StatusCode
($r.Content | ConvertFrom-Json).clientes.Count
```

**Esperado.** Saúde e análise retornam HTTP 200. O endpoint de análise devolve os dados em JSON.

**Observado.** A saúde retornou HTTP 200 e `{"status":"ok"}`. O ETL retornou HTTP 200 com 35 clientes e 8 insights.

### Teste 05 — Reimportação pelo Java usando FastAPI

Com o FastAPI do Teste 04 iniciado, execute em `backend-java`:

```powershell
$env:INSIGHTFLOW_PYTHON_TEST = (Resolve-Path ../analytics-python/.venv/Scripts/python.exe).Path
$env:INSIGHTFLOW_ETL_TEST_URL = 'http://127.0.0.1:8000'
$env:INSIGHTFLOW_ETL_TEST_KEY = 'chave-apenas-para-teste-local'
.\mvnw.cmd '-Dtest=UploadIntegrationTest' test
```

**Esperado.** O Java obtém a análise por HTTP e persiste o resultado em H2. O teste consulta os dois lotes e verifica a preservação do histórico.

**Observado.** O caso de integração passou novamente via HTTP, com zero falhas, erros ou casos ignorados. O primeiro envio importou clientes, o segundo criou outro lote sem duplicar os registros e os dois históricos conservaram o nível original do cliente reclassificado.

### Teste 06 — Build da interface

Execute em `frontend-vue`.

```powershell
npm.cmd run build
npm.cmd run build -- --configLoader native
```

**Esperado.** O Vite compila a interface em `dist/`. O segundo comando é uma alternativa para o erro de carregamento no Windows.

**Observado.** O build padrão retornou `spawn EPERM` e falhou ao carregar a configuração. Com o carregador nativo, o Vite compilou 127 módulos e gerou `dist/`. Houve um aviso de tamanho do módulo de upload, com aproximadamente 509 kB após minificação.

## 4 Testes de falha

### Teste 07 — ETL sem chave e ETL com corpo vazio

Com o FastAPI do Teste 04 iniciado, execute em `analytics-python`.

```powershell
$etl = 'http://127.0.0.1:8000/etl/xlsx'
curl.exe -i --data-binary '@exemplos/CTI_Insights_modelo_upload_aula.xlsx' $etl
curl.exe -i -X POST -H 'X-ETL-Key: chave-apenas-para-teste-local' $etl
```

**Esperado.** A requisição sem chave recebe HTTP 401. A requisição com chave válida e corpo vazio recebe HTTP 422.

**Observado.** O FastAPI retornou HTTP 401 e HTTP 422, respectivamente.

### Teste 08 — Rejeições da API Java

Repita a suíte do Teste 01. Os cenários usam MockMvc e o banco H2.

**Esperado.** Arquivo inválido recebe HTTP 400. Consulta ao histórico sem sessão recebe HTTP 401. A consulta autenticada de um lote inexistente recebe HTTP 404. O login com conta pendente recebe HTTP 403.

**Observado.** As asserções desses quatro cenários passaram na suíte Java. Os casos de arquivo inválido, histórico sem sessão e lote inexistente também passaram na repetição via FastAPI.

## 5 Verificações de navegador e PostgreSQL

### Teste 09 — Fluxo manual no navegador

Com Vue e Java iniciados, entre com o administrador, envie a planilha fictícia, confirme a prévia, selecione o lote e exporte o CSV em Relatórios. Depois, abra `/dashboard` em uma janela sem sessão.

**Esperado.** O lote aparece no seletor, o CSV corresponde ao lote e o acesso sem sessão vai para o login. Nesta revisão, o frontend foi verificado pelo build.

### Teste 10 — Migrações e lote em PostgreSQL

Com um PostgreSQL de estudo, defina `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` no Java. Execute `.\mvnw.cmd spring-boot:run` em `backend-java` sem o perfil `local` e envie a planilha fictícia. No PostgreSQL, execute:

```sql
SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;
SELECT id, arquivo, processado_em FROM lote_importacao ORDER BY id DESC LIMIT 5;
```

**Esperado.** O Flyway registra V1 e V2 com sucesso e o upload deixa um lote persistido. O banco configurado no Neon e as migrações em PostgreSQL ficaram sem verificação nesta execução. A persistência funcional do lote foi observada em H2.

## 6 Diagrama de arquitetura

A visão do fluxo está no README geral. O diagrama de classes documenta o modelo de domínio.

[Diagrama de classes no repositório](https://github.com/sqlalan/InsightFlow/blob/raphael-insightflow/docs/diagrama/diagrama-classes.png)
