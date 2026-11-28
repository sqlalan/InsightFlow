"""
Banco: o UNICO arquivo do Python que conversa com o PostgreSQL (Azure ou local).

Grava o lote, os clientes, os contratos, os insights e o JSON do dashboard.
Quem cria as tabelas e o Spring Boot (Hibernate, a partir dos Models): por isso
os nomes das colunas aqui sao os mesmos das classes do pacote domain do Java.
"""
from __future__ import annotations

import json
import logging
import math
from datetime import date, datetime

import pandas as pd
from sqlalchemy import create_engine, text
from sqlalchemy.engine import Engine

from config import database_url

log = logging.getLogger("analytics")


def criar_engine() -> Engine:
    """Abre a 'porta' de conexao com o banco. pool_pre_ping testa a conexao antes de usar."""
    return create_engine(database_url(), pool_pre_ping=True)


def _nulo(valor):
    """NaN do pandas nao existe no banco: vira None, que o SQL grava como NULL."""
    if valor is None or (isinstance(valor, float) and math.isnan(valor)):
        return None
    return valor


def _data(valor) -> date:
    """Data de inicio do contrato; sem data na planilha, usa a de hoje (mesma regra de antes)."""
    if valor is None or pd.isna(valor):
        return date.today()
    return valor.date()


# ----------------------------------------------------------------- o lote
def criar_lote(engine: Engine, arquivo_nome: str, recebidas: int, invalidas: int, com_aviso: int) -> int:
    """Passo 1: registra o envio da planilha com status PROCESSANDO e devolve o id do lote."""
    with engine.begin() as conn:                               # transacao: confirma ao sair do bloco
        return conn.execute(text("""
            INSERT INTO upload_lote (arquivo_nome, enviado_em, status, total_linhas,
                                     linhas_validas, linhas_invalidas, linhas_com_aviso, mensagem)
            VALUES (:arquivo, :agora, 'PROCESSANDO', :total, 0, :invalidas, :aviso, 'ETL em andamento...')
            RETURNING id
        """), {
            "arquivo": arquivo_nome[:255], "agora": datetime.now(),
            "total": recebidas, "invalidas": invalidas, "aviso": com_aviso,
        }).scalar_one()                                        # o id gerado pelo banco


def marcar_erro(engine: Engine, lote_id: int, mensagem: str) -> None:
    """Deu errado no caminho: o lote fica com ERRO e a mensagem explica o motivo."""
    with engine.begin() as conn:
        conn.execute(text("UPDATE upload_lote SET status = 'ERRO', mensagem = :m WHERE id = :id"),
                     {"id": lote_id, "m": mensagem[:480]})


# ----------------------------------------------------------------- a carga
def gravar_resultado(engine: Engine, lote_id: int, df: pd.DataFrame, resultado: dict,
                     lista_insights: list[dict]) -> dict:
    """
    Passos 2 a 6, em UMA transacao: ou o lote inteiro e gravado, ou nada muda.

    A carteira da CTI e uma so: se o cliente CTI001 ja existe, ele e atualizado
    (ON CONFLICT ... DO UPDATE) em vez de duplicado, e passa a apontar para este
    lote. Os contratos dele sao trocados pelos da planilha nova.
    """
    with engine.begin() as conn:
        consultores: dict[str, int] = {}                       # cache: nome -> id (evita repetir o SELECT)
        servicos: dict[str, int] = {}

        def id_de(tabela: str, nome: str, cache: dict[str, int]) -> int:
            """Acha ou cria um consultor/servico e devolve o id."""
            if nome not in cache:
                conn.execute(text(f"INSERT INTO {tabela} (nome) VALUES (:n) ON CONFLICT (nome) DO NOTHING"),
                             {"n": nome})                      # ja existe? nao faz nada (nao repete)
                cache[nome] = conn.execute(text(f"SELECT id FROM {tabela} WHERE nome = :n"),
                                           {"n": nome}).scalar_one()
            return cache[nome]

        contratos = 0
        for linha in df.itertuples(index=False):               # um cliente por linha tratada
            cliente_id = conn.execute(text("""
                INSERT INTO cliente (codigo_cti, nome, segmento, nivel, faturamento_anual,
                                     cidade, uf, consultor_id, lote_id)
                VALUES (:codigo, :nome, :segmento, :nivel, :fat, :cidade, :uf, :consultor, :lote)
                ON CONFLICT (codigo_cti) DO UPDATE SET
                    nome = EXCLUDED.nome, segmento = EXCLUDED.segmento, nivel = EXCLUDED.nivel,
                    faturamento_anual = EXCLUDED.faturamento_anual, cidade = EXCLUDED.cidade,
                    uf = EXCLUDED.uf, consultor_id = EXCLUDED.consultor_id, lote_id = EXCLUDED.lote_id
                RETURNING id
            """), {
                "codigo": linha.cliente_cti[:40],
                "nome": _nulo(linha.nome_cliente),
                "segmento": linha.segmento[:80],
                "nivel": linha.nivel,
                "fat": _nulo(linha.faturamento_anual),
                "cidade": _nulo(linha.cidade),
                "uf": _nulo(linha.uf),
                "consultor": id_de("consultor", linha.consultor[:120], consultores),
                "lote": lote_id,
            }).scalar_one()

            conn.execute(text("DELETE FROM contrato WHERE cliente_id = :c"), {"c": cliente_id})
            for nome_servico in linha.servicos_contratados:    # um contrato por servico contratado
                conn.execute(text("""
                    INSERT INTO contrato (data_inicio, status, cliente_id, servico_id)
                    VALUES (:inicio, :status, :cliente, :servico)
                """), {
                    "inicio": _data(linha.data_inicio), "status": linha.status, "cliente": cliente_id,
                    "servico": id_de("servico", nome_servico[:120], servicos),
                })
                contratos += 1

        # Os insights gerais descrevem a carteira atual: os da planilha anterior saem.
        conn.execute(text("DELETE FROM insight WHERE cliente_id IS NULL"))
        for item in lista_insights:
            conn.execute(text("""
                INSERT INTO insight (tipo, descricao, gerado_em, segmento, participacao_percentual,
                                     faturamento_medio, faturamento_mediano, servico_nome, total_contratos)
                VALUES (:tipo, :descricao, :agora, :segmento, :participacao,
                        :medio, :mediano, :servico, :total)
            """), {
                "tipo": item["tipo"], "descricao": item["descricao"][:400], "agora": datetime.now(),
                "segmento": item.get("segmento"), "participacao": item.get("participacao_percentual"),
                "medio": item.get("faturamento_medio"), "mediano": item.get("faturamento_mediano"),
                "servico": item.get("servico"), "total": item.get("total_contratos"),
            })

        conn.execute(text("INSERT INTO estatistica_lote (lote_id, gerado_em, resultado) VALUES (:l, :g, :r)"),
                     {"l": lote_id, "g": datetime.now(),
                      "r": json.dumps(resultado, ensure_ascii=False)})   # o JSON vai como texto

        conn.execute(text("""
            UPDATE upload_lote SET status = 'PROCESSADO', linhas_validas = :validas, mensagem = :m
            WHERE id = :id
        """), {"id": lote_id, "validas": len(df),
               "m": f"ETL concluído: {len(df)} clientes e {contratos} contratos gravados."})

    log.info("Lote %s gravado: %s clientes, %s contratos", lote_id, len(df), contratos)
    return {"clientes": len(df), "contratos": contratos, "insights": len(lista_insights)}
