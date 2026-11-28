"""
Confere as tres partes do InsightFlow CTI no ar (passo 5 do roteiro de deploy).

    python testes/testar_tudo.py --back https://<app-java>.azurewebsites.net \
                                 --python https://<app-python>.azurewebsites.net

Login (opcional, para testar as rotas protegidas): --email e --senha, ou as
variaveis ADMIN_EMAIL e ADMIN_PASSWORD. Sem argumentos, testa o computador local
(localhost:8080 e localhost:8000).

Nada e gravado no banco: o Python e testado pelo /testar, que so calcula.
Usa so a biblioteca padrao do Python (nao precisa de pip install).
"""
from __future__ import annotations

import argparse
import json
import os
import sys
import urllib.error
import urllib.request
from pathlib import Path

AMOSTRA = Path(__file__).resolve().parent.parent / "analytics-python" / "amostras" / "clientes.json"
resultados: list[tuple[str, str, str]] = []   # (situacao, teste, detalhe)


def chamar(metodo: str, url: str, corpo=None, token: str | None = None) -> tuple[int, object]:
    """Faz a requisicao e devolve (status, JSON). Status 0 = nao conectou."""
    cabecalhos = {"Content-Type": "application/json"}
    if token:
        cabecalhos["Authorization"] = f"Bearer {token}"
    dados = json.dumps(corpo).encode("utf-8") if corpo is not None else None
    pedido = urllib.request.Request(url, data=dados, method=metodo, headers=cabecalhos)
    try:
        # 120 s: no plano gratis da Azure o servidor "dorme" e o primeiro pedido demora.
        with urllib.request.urlopen(pedido, timeout=120) as resposta:
            return resposta.status, json.loads(resposta.read() or b"null")
    except urllib.error.HTTPError as erro:
        try:
            return erro.code, json.loads(erro.read() or b"null")
        except json.JSONDecodeError:
            return erro.code, None
    except (urllib.error.URLError, TimeoutError) as erro:
        return 0, str(erro)


def registrar(ok: bool, teste: str, detalhe: str = "", aviso: bool = False) -> None:
    situacao = "OK" if ok else ("AVISO" if aviso else "FALHA")
    resultados.append((situacao, teste, detalhe))
    print(f"[{situacao:5}] {teste}" + (f" — {detalhe}" if detalhe else ""))


def testar_python(base: str) -> None:
    status, corpo = chamar("GET", f"{base}/saude")
    registrar(status == 200 and corpo == {"status": "ok"}, "Python GET /saude", f"HTTP {status}: {corpo}")

    amostra = json.loads(AMOSTRA.read_text(encoding="utf-8"))
    status, corpo = chamar("POST", f"{base}/testar", amostra)
    resumo = corpo.get("resumo", {}) if isinstance(corpo, dict) else {}
    registrar(status == 200 and resumo.get("totalClientes") == 2 and resumo.get("media") == 1135000.0,
              "Python POST /testar (amostras/clientes.json)",
              f"HTTP {status}: clientes={resumo.get('totalClientes')} media={resumo.get('media')}")


def testar_java(base: str, email: str | None, senha: str | None) -> None:
    status, corpo = chamar("GET", f"{base}/api/health")
    registrar(status == 200 and isinstance(corpo, dict) and corpo.get("status") == "ok",
              "Java GET /api/health", f"HTTP {status}: {corpo}")

    status, _ = chamar("GET", f"{base}/api/dashboard")
    registrar(status == 401, "Java protege /api/dashboard sem login", f"HTTP {status} (esperado 401)")

    if not (email and senha):
        registrar(False, "Login", "pulado: informe --email e --senha (ou ADMIN_EMAIL/ADMIN_PASSWORD)", aviso=True)
        return
    status, corpo = chamar("POST", f"{base}/api/auth/login", {"email": email, "password": senha, "remember": False})
    token = corpo.get("token") if isinstance(corpo, dict) else None
    registrar(status == 200 and bool(token), "Java POST /api/auth/login", f"HTTP {status}")
    if not token:
        return

    status, corpo = chamar("GET", f"{base}/api/dashboard", token=token)
    if status == 404:
        registrar(False, "Java GET /api/dashboard", "nenhuma planilha processada ainda: envie uma pelo site",
                  aviso=True)
    else:
        lote = corpo.get("lote", {}) if isinstance(corpo, dict) else {}
        clientes = ((corpo or {}).get("estatisticas") or {}).get("resumo", {}).get("totalClientes")
        registrar(status == 200 and lote.get("status") == "PROCESSADO", "Java GET /api/dashboard",
                  f"HTTP {status}: lote {lote.get('id')} {lote.get('status')}, {clientes} clientes")

    status, corpo = chamar("POST", f"{base}/api/clientes/validar", json.loads(AMOSTRA.read_text(encoding="utf-8")),
                           token=token)
    registrar(status == 200 and isinstance(corpo, list) and corpo[0].get("consultor") == "Ana Souza",
              "Java POST /api/clientes/validar (aula 10)", f"HTTP {status}")


def main() -> int:
    parser = argparse.ArgumentParser(description="Confere o InsightFlow CTI publicado")
    parser.add_argument("--back", default="http://localhost:8080", help="endereco do Spring (sem /api)")
    parser.add_argument("--python", default="http://localhost:8000", help="endereco do FastAPI")
    parser.add_argument("--email", default=os.getenv("ADMIN_EMAIL"))
    parser.add_argument("--senha", default=os.getenv("ADMIN_PASSWORD"))
    args = parser.parse_args()

    print(f"Python: {args.python}\nJava:   {args.back}\n")
    testar_python(args.python.rstrip("/"))
    testar_java(args.back.rstrip("/"), args.email, args.senha)

    falhas = sum(1 for situacao, _, _ in resultados if situacao == "FALHA")
    avisos = sum(1 for situacao, _, _ in resultados if situacao == "AVISO")
    oks = len(resultados) - falhas - avisos
    print(f"\n{oks} OK · {avisos} AVISO · {falhas} FALHA")
    return 1 if falhas else 0


if __name__ == "__main__":
    sys.exit(main())
