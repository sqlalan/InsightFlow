"""
Coordena o trabalho do Python sobre um lote (chamado pela API em api.py).

O Spring envia as linhas validas; aqui elas sao limpas (limpeza.py),
analisadas (analise.py e insights.py) e gravadas no banco (banco.py).
"""
from __future__ import annotations

import logging

import pandas as pd

import analise
import banco
import insights
import limpeza

log = logging.getLogger("analytics")


def analisar(linhas: list[dict], recebidas: int) -> tuple[pd.DataFrame, dict, list[dict]]:
    """T do ETL, sem banco: limpa, calcula e escreve as frases. Usado pelo /etl e pelo /testar."""
    df, relatorio = limpeza.tratar(limpeza.de_linhas(linhas))
    if df.empty:
        raise ValueError("depois do tratamento não sobrou nenhuma linha válida")
    estatisticas = analise.calcular_estatisticas(df)
    estatisticas["relatorio_tratamento"] = relatorio
    lista_insights = insights.gerar(df, estatisticas, relatorio)
    resultado = analise.sanitizar(analise.montar_dashboard(df, estatisticas, lista_insights, recebidas))
    return df, resultado, lista_insights


def processar_lote(engine, arquivo_nome: str, linhas: list[dict], recebidas: int,
                   invalidas: int = 0, com_aviso: int = 0) -> dict:
    """Cria o lote, trata, calcula e grava. Se der erro, o lote fica com ERRO e a falha sobe para a API."""
    lote_id = banco.criar_lote(engine, arquivo_nome, recebidas, invalidas, com_aviso)  # 1. PROCESSANDO
    try:
        if not linhas:
            raise ValueError("o backend não enviou linhas válidas")
        df, resultado, lista_insights = analisar(linhas, recebidas)                     # 2 a 4. tratar e calcular
        totais = banco.gravar_resultado(engine, lote_id, df, resultado, lista_insights)  # 5. gravar
    except Exception as erro:  # noqa: BLE001 - qualquer falha precisa aparecer na tela do usuario
        log.exception("Falha no lote %s", lote_id)
        banco.marcar_erro(engine, lote_id, f"Falha no ETL: {erro}")
        raise
    log.info("Lote %s processado.", lote_id)
    return {"loteId": lote_id, **totais, "recusadas": len(linhas) - totais["clientes"]}
