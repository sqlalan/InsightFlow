"""Configuracao da conexao com o banco. Le as variaveis do arquivo .env (pasta analytics-python)."""
import os                                                      # os: le variaveis de ambiente
from pathlib import Path                                       # Path: trabalha com caminhos de arquivo

from dotenv import load_dotenv                                 # load_dotenv: le o arquivo .env
from sqlalchemy.engine import URL                              # URL: monta o endereco do banco

# Le o .env desta pasta. Na Azure nao existe .env: as mesmas variaveis sao
# cadastradas em "Variaveis de ambiente" do Aplicativo Web e o os.getenv le dali.
load_dotenv(Path(__file__).resolve().parent / ".env")


def database_url() -> URL:
    """Endereco do PostgreSQL montado com DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD e DB_SSLMODE.

    Os valores padrao sao os mesmos do Spring (application.properties), para o
    Java e o Python acharem o mesmo banco local sem configurar nada.
    No Azure Database for PostgreSQL use DB_SSLMODE=require.
    """
    return URL.create(
        "postgresql+psycopg",                                  # driver: psycopg conversa com o PostgreSQL
        username=os.getenv("DB_USER", "postgres"),             # usuario
        password=os.getenv("DB_PASSWORD", "postgres"),         # senha
        host=os.getenv("DB_HOST", "localhost"),                # servidor (no Azure termina em .postgres.database.azure.com)
        port=int(os.getenv("DB_PORT", "5432")),                # porta padrao do PostgreSQL
        database=os.getenv("DB_NAME", "ctiinsights"),          # nome do banco
        query={"sslmode": os.getenv("DB_SSLMODE", "prefer")},  # require = conexao criptografada (o Azure exige)
    )
