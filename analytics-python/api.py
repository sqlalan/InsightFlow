# ============================================================================
# api.py - a porta de entrada do Python: transforma o ETL em uma API (FastAPI).
# O Spring chama POST /etl com as linhas validas; o Python limpa, calcula e GRAVA no banco.
# Como ligar:  uvicorn api:app --port 8000      (tela de testes em http://localhost:8000/docs)
# ============================================================================
import hmac
import logging                                                                   # logging: mensagens no terminal
import os                                                                        # os: le a variavel ETL_API_KEY
from io import BytesIO
from time import perf_counter
from typing import Any, Literal
from zipfile import BadZipFile

from fastapi import Depends, FastAPI, Header, HTTPException, Request
from openpyxl.utils.exceptions import InvalidFileException
from pydantic import BaseModel                                                   # BaseModel: o "molde" do JSON recebido
from sqlalchemy import text                                                      # text: SQL escrito a mao
from starlette.concurrency import run_in_threadpool
from xlrd import XLRDError

import analise
import config  # noqa: F401 - importar ja carrega o .env (senha do banco e ETL_API_KEY)
import insights
import limpeza
from main import analisar, processar_lote                                        # o trabalho de verdade fica no main.py

logging.basicConfig(level=logging.INFO, format="%(levelname)s %(name)s: %(message)s")
log = logging.getLogger("analytics")
app = FastAPI(title="InsightFlow CTI — ETL em Python")                           # nome que aparece no topo do /docs
_engine = None                                                                   # conexao com o banco, criada no 1º uso
LIMITE_PLANILHA_BYTES = 10 * 1024 * 1024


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


def exigir_chave_etl(x_etl_key: str = Header(default="")) -> None:
    chave = os.getenv("ETL_API_KEY", "").strip()
    if not chave and os.getenv("RENDER") == "true":
        raise HTTPException(status_code=503, detail="A chave do ETL não foi configurada.")
    if chave and not hmac.compare_digest(x_etl_key.encode(), chave.encode()):
        raise HTTPException(status_code=401, detail="Chave do ETL inválida.")


@app.post("/etl", dependencies=[Depends(exigir_chave_etl)])
def etl(pedido: Pedido) -> dict:
    if not pedido.linhas:                                                        # nenhuma linha valida?
        raise HTTPException(status_code=422, detail="Nenhuma linha válida foi enviada.")
    try:                                                                         # cria o lote, limpa, calcula e grava
        resumo = processar_lote(_engine_azure(), pedido.arquivoNome, pedido.linhas,
                                pedido.recebidas, pedido.invalidas, pedido.comAviso)
    except Exception as erro:
        log.error("Falha ao processar o lote: %s", type(erro).__name__)
        raise HTTPException(status_code=500, detail="Falha ao processar o lote.") from erro
    return {"ok": True, **resumo}                                                # 200: loteId e o que foi gravado


def analisar_planilha_legada(arquivo: BytesIO, formato: str) -> dict:
    inicio = perf_counter()
    try:
        engine = "openpyxl" if formato == "xlsx" else "xlrd"
        df, relatorio = limpeza.tratar(limpeza.carregar(arquivo, engine=engine))
        if df.empty:
            raise ValueError("Planilha sem linhas válidas")
    except (ValueError, BadZipFile, InvalidFileException, XLRDError) as erro:
        raise HTTPException(422, "Planilha inválida ou sem registros para analisar.") from erro
    indicadores = analise.calcular_estatisticas(df)
    indicadores["relatorio_tratamento"] = relatorio
    return analise.sanitizar({
        "clientes": analise.montar_clientes(df),
        "indicadores": indicadores,
        "insights": insights.gerar(df, indicadores, relatorio),
        "duracaoMs": int((perf_counter() - inicio) * 1000),
    })


@app.post("/etl/{formato}", dependencies=[Depends(exigir_chave_etl)], include_in_schema=False)
async def etl_legado(formato: Literal["xlsx", "xls"], request: Request) -> dict:
    """Atende o Spring anterior enquanto o novo deploy fica pronto ou durante rollback."""
    with BytesIO() as arquivo:
        async for parte in request.stream():
            if arquivo.tell() + len(parte) > LIMITE_PLANILHA_BYTES:
                raise HTTPException(413, "A planilha excede 10 MB.")
            arquivo.write(parte)
        arquivo.seek(0)
        return await run_in_threadpool(analisar_planilha_legada, arquivo, formato)


@app.post("/testar")                                                             # POST /testar: so limpa e calcula, NAO grava
def testar(linhas: list[dict[str, Any]]) -> dict:                                # corpo = amostras/clientes.json
    try:
        _, resultado, _ = analisar(linhas, len(linhas))
    except ValueError as erro:
        raise HTTPException(status_code=422, detail=str(erro)) from erro
    return resultado                                                             # o mesmo JSON que iria para o banco


@app.get("/lotes", dependencies=[Depends(exigir_chave_etl)])
def listar_lotes() -> list[dict]:
    with _engine_azure().connect() as conn:                                      # conecta no banco do .env
        sql = text("SELECT id, arquivo_nome, status, mensagem FROM upload_lote ORDER BY id DESC")
        linhas = conn.execute(sql).mappings().all()                              # executa e pega todas as linhas
    return [dict(linha) for linha in linhas]                                     # devolve a lista como JSON
