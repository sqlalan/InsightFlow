import hmac
import os
from io import BytesIO
from time import perf_counter
from typing import Literal
from zipfile import BadZipFile

from fastapi import FastAPI, Header, HTTPException, Request
from openpyxl.utils.exceptions import InvalidFileException
from starlette.concurrency import run_in_threadpool
from xlrd import XLRDError

from analise import analisar_planilha, sanitizar

app = FastAPI(title="InsightFlow CTI — análise de planilhas")
LIMITE_BYTES = 10 * 1024 * 1024


@app.get("/saude")
def saude():
    return {"status": "ok"}


def analisar(entrada: BytesIO, formato: str):
    inicio = perf_counter()
    try:
        engine = "openpyxl" if formato == "xlsx" else "xlrd"
        _, resultado = analisar_planilha(entrada, engine=engine)
    except (ValueError, BadZipFile, InvalidFileException, XLRDError) as erro:
        raise HTTPException(422, "Planilha inválida ou sem registros para analisar.") from erro
    resultado["duracaoMs"] = int((perf_counter() - inicio) * 1_000)
    return sanitizar(resultado)


@app.post("/etl/{formato}")
async def etl(
    formato: Literal["xlsx", "xls"], request: Request, x_etl_key: str = Header(default="")
):
    chave = os.environ.get("ETL_API_KEY", "")
    if not chave:
        raise HTTPException(503, "A chave do serviço de análise não está configurada.")
    if not hmac.compare_digest(x_etl_key.encode(), chave.encode()):
        raise HTTPException(401, "Credencial do serviço inválida.")

    with BytesIO() as arquivo:
        async for parte in request.stream():
            if arquivo.tell() + len(parte) > LIMITE_BYTES:
                raise HTTPException(413, "A planilha excede 10 MB.")
            arquivo.write(parte)
        if not arquivo.tell():
            raise HTTPException(422, "A planilha está vazia.")
        arquivo.seek(0)
        return await run_in_threadpool(analisar, arquivo, formato)
