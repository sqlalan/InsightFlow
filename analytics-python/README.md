# InsightFlow CTI · Ciência de dados

Serviço FastAPI do ETL. Recebe do Java as linhas validadas, padroniza os dados, calcula indicadores e grava o resultado no PostgreSQL. O Java consulta esse resultado para o dashboard.

## 1. Stack e API

FastAPI e Uvicorn servem a API. Pydantic valida o corpo das requisições. pandas e NumPy tratam as tabelas, SciPy calcula testes e correlações, SQLAlchemy e psycopg acessam o PostgreSQL e python-dotenv carrega o ambiente. Pydantic e NumPy são dependências transitivas do [requirements.txt](requirements.txt). A análise de arquivos locais usa também openpyxl/xlrd e Matplotlib.

Em produção, o Java recebe a origem HTTPS do FastAPI por `ETL_BASE_URL`, ligada a `RENDER_EXTERNAL_URL` no [Blueprint](../render.yaml). Consulte a URL externa do serviço `insightflow-analytics` no painel do Render e acrescente a rota correspondente. A instância pública dos anexos respondeu nas três rotas abaixo. Seu OpenAPI usa o título CTI Insights e expõe um conjunto diferente de rotas. O vínculo dessa origem com o Java do InsightFlow precisa ser confirmado no painel do Render.

| Recurso | Local | Origem do deploy integrado | Instância pública dos anexos |
| --- | --- | --- | --- |
| Saúde | [GET /saude](http://localhost:8000/saude) | `ETL_BASE_URL/saude` | [Saúde](https://cti-python.onrender.com/saude) |
| Swagger UI | [/docs](http://localhost:8000/docs) | `ETL_BASE_URL/docs` | [Swagger](https://cti-python.onrender.com/docs) |
| ReDoc | [/redoc](http://localhost:8000/redoc) | `ETL_BASE_URL/redoc` | [ReDoc](https://cti-python.onrender.com/redoc) |

| Rota | Comportamento |
| --- | --- |
| `GET /saude` | Retorna `{"status":"ok"}` para verificar o processo HTTP. |
| `POST /etl` | Recebe `arquivoNome`, `recebidas`, `invalidas`, `comAviso` e a lista `linhas`. Responde `200` com `ok`, `loteId` e contagens. |
| `POST /testar` | Recebe uma lista de linhas e devolve indicadores e insights sem gravar no banco. |
| `GET /lotes` | Retorna ID, arquivo, status e mensagem dos lotes, do mais novo ao mais antigo. |
| `POST /etl/{formato}` | Compatibilidade com planilhas binárias `xlsx` ou `xls` de até 10 MB. Retorna a análise sem persistir e fica fora do Swagger. |

O ETL e a listagem de lotes usam o cabeçalho `X-ETL-Key`, assim como a rota legada. Chave ausente ou incorreta com segredo configurado recebe `401`. No Render, a falta do segredo no servidor resulta em `503`. Uma lista vazia recebe `422` em `/etl`. Falha no processamento recebe `500`.

## 2. Pipeline e histórico de lotes

```mermaid
flowchart TD
    J["Spring Boot · POST /etl"] --> A["api.py · valida pedido e chave"]
    A --> M["main.py · processar_lote"]
    M --> B1["banco.py · cria lote PROCESSANDO"]
    B1 --> L["limpeza.py · padroniza os registros"]
    L --> C["analise.py · calcula estatísticas"]
    C --> I["insights.py · gera análises em português"]
    I --> B2["banco.py · persiste o resultado e marca PROCESSADO"]
    B2 --> DB[("PostgreSQL")]
    B2 --> R["HTTP 200 · resumo do lote"]
    L -.-> F["banco.py · tenta marcar ERRO após a criação do lote"]
    C -.-> F
    I -.-> F
    B2 -.-> F
    F --> X["HTTP 500"]
```

O registro inicial do lote é confirmado em uma transação. Em outra, `gravar_resultado` atualiza clientes pelo código CTI, reaproveita consultores, segmentos e serviços, recria contratos dos clientes do lote e atualiza os insights agregados. Na mesma transação, salva o JSON em `estatistica_lote` e confirma o status `PROCESSADO`. Se o processamento falhar, a transação de resultados é revertida e `main.py` tenta registrar `ERRO` com a mensagem.

## 3. Limpeza e descarte

O ETL converte as chaves do JSON em `snake_case` e usa os mesmos nomes internos do leitor de Excel.

| Campo | Entrada | Resultado |
| --- | --- | --- |
| Cabeçalho | `FATURAMENTO  ANUAL`, `codigoCliente` | `faturamento_anual`, `cliente_cti`. |
| Código | ` cti-001 ` | `CTI-001`. |
| Segmento | `IND.`, `Industria`, `industrial` | `Indústria`. Vazio vira `Não informado`. |
| Consultor e preposições | ` ANA DE SOUZA ` | O Python produz `Ana De Souza`, pela regra `title()`. A prévia em Vue usa `Ana de Souza`. |
| Nome e cidade | ` São   Paulo ` | `São Paulo`. Vazios em campos opcionais ficam nulos. |
| Serviços | `Link Dedicado; cloud / TELEFONIA; cloud` | `Link Dedicado`, `Cloud`, `Telefonia`, removendo repetições. |
| Nível | `Nível A` | `A`. Quando a normalização não reconhece nível, o padrão é `C`. |
| Data | `31/10/2026` | Data equivalente a `2026-10-31`. A interpretação prioriza o dia e datas inválidas viram `NaT`. |
| Faturamento | `R$ 1.250.000,00`, `1,2 mi`, `Até 360 mil` | `1250000.0`, `1200000.0` e `180000.0`. As faixas textuais usam valores representativos. |

Colunas internas obrigatórias: `consultor`, `cliente_cti`, `segmento`, `nivel`, `faturamento_anual` e `servicos_contratados`. O pipeline rejeita a transformação se faltarem colunas. Descarta linhas sem código e mantém a última ocorrência de cada código duplicado. Faturamento numérico não positivo ou valor sem conversão fica ausente. Falta de data ou valor pode ser registrada sem descartar o cliente. No fluxo integrado, Vue e Java já aplicam suas próprias regras de entrada.

## 4. Estatísticas e insights

`analise.py` calcula média, mediana (Q2), moda, desvio padrão e variância amostrais (`ddof=1`), mínimo, máximo, amplitude (`máximo − mínimo`), Q1, Q3 e P90 sobre valores disponíveis. Com uma observação, desvio e variância são zero. O coeficiente de variação percentual pode ser obtido por `100 × desvio padrão / média`, para média diferente de zero. O módulo fornece a média e o desvio padrão e não calcula esse coeficiente diretamente.

A análise inclui agrupamentos da carteira, evolução mensal, correlações de Pearson e Spearman entre faturamento e quantidade de serviços, teste de normalidade Shapiro-Wilk e teste de associação qui-quadrado. `insights.py` usa os indicadores e o relatório de tratamento para descrever segmentos, faturamento, serviços, níveis e qualidade dos dados.

## 5. Execução local

Na pasta `analytics-python`, com Python 3.12+:

```powershell
Copy-Item .env.example .env
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m uvicorn api:app --port 8000
```

Em macOS/Linux, use `cp` e `.venv/bin/python`. Para gravar, conecte os dois serviços à mesma base e espere o Java aplicar as migrações. Na configuração local, `ETL_API_KEY` pode ficar vazia.

| Variável | Uso |
| --- | --- |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | Host, porta e base. Padrão local `localhost:5432/ctiinsights`. |
| `DB_USER`, `DB_PASSWORD` | Credenciais. Padrão local `postgres` para ambas. |
| `DB_SSLMODE` | `prefer` no exemplo local, `require` para Neon. |
| `ETL_API_KEY` | Mesmo valor de `ETL_KEY` ou `ETL_API_KEY` no Java. |

Em outro terminal, na mesma pasta:

```powershell
Invoke-RestMethod http://localhost:8000/saude
curl.exe --fail -H "Content-Type: application/json" --data-binary "@amostras/clientes.json" http://localhost:8000/testar
.\.venv\Scripts\python.exe -m unittest discover tests
.\.venv\Scripts\python.exe testar_conexao.py
```

A rota de saúde retorna `ok`. `/testar` devolve o JSON calculado com a [amostra](amostras/clientes.json), sem precisar do PostgreSQL. `testar_conexao.py` inspeciona a versão da base e o histórico de lotes. Para analisar um Excel e gerar arquivos locais:

```powershell
.\.venv\Scripts\python.exe analise.py --entrada exemplos/CTI_Insights_modelo_upload_aula.xlsx --saida output
```

## 6. Mapa de manutenção

| Arquivo | Responsabilidade |
| --- | --- |
| [api.py](api.py) e [main.py](main.py) | Rotas, modelos de entrada e coordenação do lote. |
| [limpeza.py](limpeza.py) | Cabeçalhos, sinônimos, datas, valores e qualidade. |
| [analise.py](analise.py), [insights.py](insights.py) e [graficos.py](graficos.py) | Estatísticas, dados do dashboard, frases e gráficos para estudo. |
| [banco.py](banco.py) e [config.py](config.py) | Conexão, variáveis e transações SQL. |
| [tests/](tests/) | Testes de limpeza e transformação. |
