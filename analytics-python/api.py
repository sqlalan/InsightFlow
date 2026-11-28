# ============================================================================
# api.py - a porta de entrada do Python: transforma o ETL em uma API (FastAPI).
# O Spring chama POST /etl com as linhas validas; o Python limpa, calcula e GRAVA no banco.
# Como ligar:  uvicorn api:app --port 8000      (tela de testes em http://localhost:8000/docs)
# ============================================================================
import logging                                                                   # logging: mensagens no terminal
import os                                                                        # os: le a variavel ETL_API_KEY
from typing import Any                                                           # Any: "qualquer tipo de valor"

from fastapi import FastAPI, Header, HTTPException                               # FastAPI cria a API; Header le cabecalhos
from pydantic import BaseModel                                                   # BaseModel: o "molde" do JSON recebido
from sqlalchemy import text                                                      # text: SQL escrito a mao

import config  # noqa: F401 - importar ja carrega o .env (senha do banco e ETL_API_KEY)
from main import analisar, processar_lote                                        # o trabalho de verdade fica no main.py

logging.basicConfig(level=logging.INFO, format="%(levelname)s %(name)s: %(message)s")
log = logging.getLogger("analytics")
app = FastAPI(title="InsightFlow CTI — ETL em Python")                           # nome que aparece no topo do /docs
_engine = None                                                                   # conexao com o banco, criada no 1º uso


class Pedido(BaseModel):                                                         # o formato do JSON que o Spring envia
    arquivoNome: str = "planilha"                                                # nome da planilha (texto; padrao "planilha")
    recebidas: int                                                               # linhas lidas na planilha: obrigatorio
    invalidas: int = 0                                                           # linhas com erro, que ficaram no front
    comAviso: int = 0                                                            # linhas boas com algum aviso
    linhas: list[dict[str, Any]]                                                 # so as linhas validas, uma por cliente


def _engine_azure():
    """Conexao com o banco do .env (Azure, Neon ou local). Criada uma vez so."""
    global _engine
    if _engine is None:
        import banco
        _engine = banco.criar_engine()
    return _engine


@app.get("/saude")                                                               # GET /saude: "voce esta ligado?"
def saude() -> dict:
    return {"status": "ok"}                                                      # o dicionario vira JSON sozinho


@app.post("/etl")                                                                # POST /etl: chamado pelo Spring (PythonEtlService)
def etl(pedido: Pedido, x_etl_key: str | None = Header(default=None)) -> dict:   # x_etl_key: cabecalho X-ETL-Key
    chave = os.getenv("ETL_API_KEY", "").strip()                                 # chave combinada com o Spring (vazia = sem chave)
    if chave and x_etl_key != chave:                                             # tem chave e a enviada e diferente?
        raise HTTPException(status_code=401, detail="Chave do ETL inválida.")    # 401 = nao autorizado
    if not pedido.linhas:                                                        # nenhuma linha valida?
        raise HTTPException(status_code=422, detail="Nenhuma linha válida foi enviada.")
    try:                                                                         # cria o lote, limpa, calcula e grava
        resumo = processar_lote(_engine_azure(), pedido.arquivoNome, pedido.linhas,
                                pedido.recebidas, pedido.invalidas, pedido.comAviso)
    except Exception as erro:  # noqa: BLE001 - o motivo volta para o Spring mostrar na tela
        raise HTTPException(status_code=500, detail=f"Falha no ETL: {erro}") from erro
    return {"ok": True, **resumo}                                                # 200: loteId e o que foi gravado


@app.post("/testar")                                                             # POST /testar: so limpa e calcula, NAO grava
def testar(linhas: list[dict[str, Any]]) -> dict:                                # corpo = amostras/clientes.json
    try:
        _, resultado, _ = analisar(linhas, len(linhas))
    except ValueError as erro:
        raise HTTPException(status_code=422, detail=str(erro)) from erro
    return resultado                                                             # o mesmo JSON que iria para o banco


@app.get("/lotes")                                                               # GET /lotes: desafio da aula de FastAPI
def listar_lotes() -> list[dict]:
    with _engine_azure().connect() as conn:                                      # conecta no banco do .env
        sql = text("SELECT id, arquivo_nome, status, mensagem FROM upload_lote ORDER BY id DESC")
        linhas = conn.execute(sql).mappings().all()                              # executa e pega todas as linhas
    return [dict(linha) for linha in linhas]                                     # devolve a lista como JSON
