"""
Testes do caminho do POST /etl sem banco: JSON do Spring -> limpeza -> JSON do dashboard.

Rodar de dentro de analytics-python:
    python -m unittest discover tests
"""

import json
import unittest
from pathlib import Path

import limpeza
from main import analisar

AMOSTRA = json.loads((Path(__file__).resolve().parent.parent / "amostras" / "clientes.json")
                     .read_text(encoding="utf-8"))


class TestJsonDoSpring(unittest.TestCase):

    def test_camel_case_vira_cabecalho_da_planilha(self):
        self.assertEqual(limpeza.camel_para_snake("codigoCliente"), "codigo_cliente")
        self.assertEqual(limpeza.camel_para_snake("uf"), "uf")
        df = limpeza.de_linhas(AMOSTRA)
        for coluna in ("cliente_cti", "nivel", "data_inicio", "nome_cliente", "cidade", "uf"):
            self.assertIn(coluna, df.columns)

    def test_linha_sem_coluna_obrigatoria_e_recusada(self):
        with self.assertRaises(ValueError):
            limpeza.de_linhas([{"codigoCliente": "CTI001"}])


class TestAnalisar(unittest.TestCase):
    """Mesmos numeros do roteiro da aula para amostras/clientes.json."""

    def setUp(self):
        self.df, self.resultado, self.insights = analisar(AMOSTRA, len(AMOSTRA))

    def test_resumo(self):
        resumo = self.resultado["resumo"]
        self.assertEqual(resumo["totalClientes"], 2)
        self.assertEqual(resumo["media"], 1135000.0)
        self.assertEqual(resumo["mediana"], 1135000.0)
        self.assertEqual(resumo["desvioPadrao"], 1011162.7)

    def test_padronizacao(self):
        consultores = [item["consultor"] for item in self.resultado["porConsultor"]]
        segmentos = [item["segmento"] for item in self.resultado["porSegmento"]]
        self.assertIn("Ana Souza", consultores)
        self.assertIn("Indústria", segmentos)
        self.assertEqual(self.resultado["topClientes"][0]["nome"], "Metalúrgica Horizonte")

    def test_chaves_que_o_dashboard_le(self):
        for chave in ("resumo", "porSegmento", "porNivel", "porConsultor", "porServico",
                      "porMes", "topClientes", "qualidade", "insights"):
            self.assertIn(chave, self.resultado)
        self.assertEqual(self.resultado["porMes"], [{"mes": "2025-01", "clientes": 2}])

    def test_frases_prontas(self):
        self.assertEqual(len(self.resultado["insights"]), len(self.insights))
        self.assertTrue(all(isinstance(frase, str) and frase for frase in self.resultado["insights"]))

    def test_resultado_e_json_valido(self):
        json.dumps(self.resultado, allow_nan=False)


if __name__ == "__main__":
    unittest.main()
