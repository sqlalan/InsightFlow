# analytics-python — Ciencia de Dados

Módulo de tratamento e análise da planilha comercial da CTI. No Render, o
Spring Boot envia as planilhas ao FastAPI. O Spring grava os resultados no PostgreSQL.

## Instalacao

```bash
pip install -r requirements.txt
```

## API FastAPI

Execute os comandos em PowerShell a partir de `analytics-python`.

```powershell
$env:ETL_API_KEY = 'chave-apenas-para-teste-local'
python -m uvicorn api:app --host 127.0.0.1 --port 8000
```

- `GET /saude` informa a disponibilidade HTTP.
- `POST /etl/xlsx` e `POST /etl/xls` recebem o arquivo no corpo da requisição
  como `application/octet-stream`. O cabeçalho `X-ETL-Key` é obrigatório.
  A resposta contém `clientes`, `indicadores`, `insights` e `duracaoMs`.

No Render, use `uvicorn api:app --host 0.0.0.0 --port $PORT` e mantenha
`ETL_API_KEY` nas variáveis privadas do serviço.

## Linha de comando

```bash
python analise.py --entrada exemplos/CTI_Insights_modelo_upload_aula.xlsx --saida output
python -m unittest discover tests           # testes do tratamento
```

## Arquivos

| Arquivo      | Papel |
| ------------ | ----- |
| `limpeza.py` | padroniza segmento/nivel/faturamento/servicos e remove duplicados |
| `analise.py` | ponto de entrada: estatistica descritiva, testes de hipotese e correlacao |
| `api.py` | endpoints do FastAPI para o Spring Boot |
| `insights.py`| traduz numero em frase de negocio para o dashboard |
| `graficos.py`| linha, dispersao, histograma, boxplot, barras e pizza em PNG |

## Saida (`output/`)

| Arquivo             | Consumidor |
| ------------------- | ---------- |
| `clientes.json`     | Back-end Java grava no PostgreSQL |
| `indicadores.json`  | estatisticas completas, usadas no relatorio |
| `insights.json`     | Back-end Java transforma em entidades `Insight` |
| `base_tratada.csv`  | conferencia manual do tratamento |
| `graficos/*.png`    | relatorio da UC de Ciencia de Dados |
