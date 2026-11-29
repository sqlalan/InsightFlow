# analytics-python — Ciencia de Dados (FastAPI)

Servico Python do InsightFlow CTI. O Spring envia as linhas validas da planilha
para `POST /etl`; o Python limpa, calcula as estatisticas, escreve os insights e
GRAVA tudo no PostgreSQL (Azure em producao, local no desenvolvimento).

## Instalacao

```bash
python -m venv .venv
.venv\Scripts\activate           # Mac/Linux: source .venv/bin/activate
pip install -r requirements.txt
copy .env.example .env           # Mac/Linux: cp .env.example .env  (depois preencha)
python testar_conexao.py         # deve mostrar "Conectou!"
```

## Execucao

```bash
uvicorn api:app --port 8000                  # servidor: fica esperando o Spring
python -m unittest discover tests            # testes (nao precisam de banco)
```

`http://localhost:8000/docs` abre a tela de testes do FastAPI.

## Rotas

| Metodo | Rota      | Quem chama                  | O que faz                                     | Grava? |
| ------ | --------- | --------------------------- | --------------------------------------------- | ------ |
| GET    | `/saude`  | voce ou o Spring            | confere se o servico esta ligado              | nao    |
| POST   | `/etl`    | Spring (`PythonEtlService`) | cria o lote, limpa, calcula e grava           | sim    |
| POST   | `/testar` | voce, pelo `/docs`          | so limpa e calcula (`amostras/clientes.json`) | nao    |
| GET    | `/lotes`  | voce, pelo `/docs`          | lista os lotes gravados                       | nao    |

Quando `ETL_API_KEY` estiver configurada, `/etl` e `/lotes` exigem o
cabeçalho `X-ETL-Key`. No Render a chave é obrigatória.

Configure no Spring a mesma chave em `ETL_KEY` ou `ETL_API_KEY`. Chave errada = 401.

## Arquivos

| Arquivo             | Papel |
| ------------------- | ----- |
| `api.py`            | E (entrada): as rotas do FastAPI |
| `main.py`           | `processar_lote`: cria o lote, chama a limpeza, a analise e o banco |
| `limpeza.py`        | T: converte o JSON do Spring, padroniza segmento/nivel/faturamento/servicos |
| `analise.py`        | T: estatistica descritiva, testes de hipotese, correlacao e o JSON do dashboard |
| `insights.py`       | T: traduz numero em frase de negocio |
| `banco.py`          | L: unico arquivo que fala com o banco |
| `config.py`         | monta o endereco do banco lendo o `.env` |
| `testar_conexao.py` | confere a conexao com o banco |
| `graficos.py`       | graficos PNG, usados so no modo de estudo |

## O que vai para o banco

| Tabela                 | O que guarda |
| ---------------------- | ------------ |
| `upload_lote`          | cada planilha enviada: status PROCESSANDO, PROCESSADO ou ERRO e a mensagem |
| `cliente`              | os clientes limpos (reenviar o mesmo codigo atualiza, nao duplica) |
| `consultor`, `servico` | nomes, sem repetir |
| `contrato`             | um por servico contratado |
| `insight`              | as frases da carteira atual (tela de Relatorios) |
| `estatistica_lote`     | o JSON do dashboard: resumo, porSegmento, porNivel, porConsultor, porServico, porMes, topClientes, testes e insights |

O Spring aplica as migrações do Flyway ao iniciar e prepara as tabelas para o ETL.

Com a planilha modelo da aula: 32 clientes, 4 consultores, 6 servicos e 61
contratos; media R$ 2.261.250,00 e mediana R$ 1.470.000,00.

## Modo de estudo (sem Spring e sem banco)

```bash
python analise.py --entrada exemplos/CTI_Insights_modelo_upload_aula.xlsx --saida output
```

Le a planilha direto do disco e grava `clientes.json`, `indicadores.json`,
`insights.json`, `base_tratada.csv` e os graficos em `output/`.
