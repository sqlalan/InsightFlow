# Analytics Python

O módulo padroniza cabeçalhos e valores, mantém a última ocorrência de cada código duplicado e calcula indicadores, testes estatísticos, correlações e insights. [`limpeza.py`](limpeza.py) trata a entrada. [`analise.py`](analise.py), [`insights.py`](insights.py) e [`graficos.py`](graficos.py) produzem os resultados. O Spring Boot consome a análise e grava a carteira e os lotes.

## Ambiente e linha de comando

Na pasta `analytics-python`, em PowerShell:

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe analise.py --entrada exemplos/CTI_Insights_modelo_upload_aula.xlsx --saida output
```

A linha de comando grava `clientes.json`, `indicadores.json`, `insights.json`, `base_tratada.csv` e seis PNGs em `output/graficos/` para a amostra da aula. O Java pode invocar esse modo quando roda localmente sem `ETL_BASE_URL`. Use a planilha fictícia para reproduzir o roteiro.

## Serviço FastAPI

```powershell
$env:ETL_API_KEY = 'chave-apenas-para-teste-local'
.\.venv\Scripts\python.exe -m uvicorn api:app --host 127.0.0.1 --port 8000
```

| Requisição | Resultado esperado |
| --- | --- |
| `GET /saude` | 200 e `{"status":"ok"}`. |
| `POST /etl/xlsx` ou `POST /etl/xls` | Com os bytes do Excel em `application/octet-stream` e `X-ETL-Key`, retorna 200 com `clientes`, `indicadores`, `insights` e `duracaoMs`. |
| ETL sem chave válida | 401 se o serviço tem chave configurada. 503 se o serviço iniciou sem `ETL_API_KEY`. |
| ETL acima de 10 MiB | 413. |
| ETL com arquivo vazio ou inválido | 422, com chave válida. |

A API calcula em memória. O Java usa a mesma chave e recebe a URL base por `ETL_BASE_URL`. Em Render, o comando de inicialização é `uvicorn api:app --host 0.0.0.0 --port $PORT`. [Blueprint do Render](../render.yaml).

## Testes

```powershell
.\.venv\Scripts\python.exe -m unittest discover -s tests -v
```

A suíte cobre cabeçalhos, segmentos, níveis, faturamento, serviços e seleção da última linha duplicada. [Resultados da suíte, CLI e HTTP](../docs/RELATORIO_RECHE.md).
