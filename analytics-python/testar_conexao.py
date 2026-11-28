"""Confere se o Python alcanca o PostgreSQL do .env:  python testar_conexao.py"""
from sqlalchemy import text  # text: SQL escrito a mao

from banco import criar_engine  # abre a conexao (usa o .env)

try:
    with criar_engine().connect() as conexao:
        versao = conexao.execute(text("SELECT version()")).scalar()  # pergunta a versao do PostgreSQL
        print("Conectou!", versao)
        try:
            lotes = conexao.execute(text("SELECT COUNT(*) FROM upload_lote")).scalar()
            print("Lotes no banco:", lotes)
        except Exception:  # noqa: BLE001 - a tabela ainda nao existe
            print("As tabelas ainda não foram criadas. Ligue o backend uma vez (mvnw spring-boot:run) e teste de novo.")
except Exception as erro:  # noqa: BLE001
    print("Não conectou. Confira o .env e o firewall do Azure (seu IP precisa estar liberado).")
    print("Detalhe:", str(erro).splitlines()[0])
