package br.senai.ctiinsights.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/**
 * POST /api/uploads/validadas com um "Python de mentira": um servidor HTTP do
 * proprio Java que faz o papel do FastAPI. Assim o teste confere o que o
 * Spring envia (chave, linhas padronizadas, totais) sem precisar do uvicorn.
 */
@SpringBootTest(properties = {"auth.admin-email=admin@example.com", "auth.admin-password=SenhaTeste123!"})
@ActiveProfiles("local")
@AutoConfigureMockMvc
class UploadValidadasTest {

    private static final HttpServer PYTHON_FALSO = iniciarPythonFalso();
    private static volatile int statusResposta;
    private static volatile String corpoResposta;
    private static volatile String chaveRecebida;
    private static volatile String corpoRecebido;

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private static HttpServer iniciarPythonFalso() {
        try {
            HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            servidor.createContext("/etl", troca -> {
                chaveRecebida = troca.getRequestHeaders().getFirst("X-ETL-Key");
                corpoRecebido = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                byte[] resposta = corpoResposta.getBytes(StandardCharsets.UTF_8);
                troca.getResponseHeaders().add("Content-Type", "application/json");
                troca.sendResponseHeaders(statusResposta, resposta.length);
                troca.getResponseBody().write(resposta);
                troca.close();
            });
            servidor.start();
            return servidor;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void apontarParaOPythonFalso(DynamicPropertyRegistry registro) {
        registro.add("etl.url", () -> "http://127.0.0.1:" + PYTHON_FALSO.getAddress().getPort() + "/etl");
        registro.add("etl.key", () -> "chave-teste");
    }

    @AfterAll
    static void desligar() {
        PYTHON_FALSO.stop(0);
    }

    @BeforeEach
    void limpar() {
        statusResposta = 200;
        corpoResposta = """
            {"ok": true, "loteId": 7, "clientes": 2, "contratos": 3, "insights": 5, "recusadas": 0}
            """;
        chaveRecebida = null;
        corpoRecebido = null;
    }

    private String login() throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"email":"admin@example.com","password":"SenhaTeste123!","remember":false}
                            """))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(json).path("token").asText();
    }

    private static final String LOTE = """
        {"arquivoNome": "modelo.xlsx", "recebidas": 3, "invalidas": 1, "linhas": [
          {"codigoCliente": "CTI001", "nomeCliente": "Metalúrgica Horizonte", "consultor": "ana souza",
           "segmento": "IND.", "nivelCliente": "a", "faturamentoAnual": 1850000,
           "servicosContratados": "Internet Dedicada;Firewall", "dataContratacao": "2025-01-15",
           "cidade": "Campinas", "uf": "sp"},
          {"codigoCliente": "CTI002", "nomeCliente": "Mercado Central", "consultor": "Carlos Lima",
           "segmento": "Comercio", "nivelCliente": "B", "faturamentoAnual": 420000,
           "servicosContratados": "Backup", "dataContratacao": "2025-01-30"}
        ]}
        """;

    @Test
    void enviaAsLinhasPadronizadasAoPythonComAChave() throws Exception {
        mvc.perform(post("/api/uploads/validadas").header("Authorization", login())
                        .contentType(MediaType.APPLICATION_JSON).content(LOTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.loteId").value(7))
                .andExpect(jsonPath("$.clientesGravados").value(2))
                .andExpect(jsonPath("$.contratosGravados").value(3))
                .andExpect(jsonPath("$.linhasRecebidas").value(3));

        assertEquals("chave-teste", chaveRecebida);
        JsonNode pedido = mapper.readTree(corpoRecebido);
        assertEquals("modelo.xlsx", pedido.path("arquivoNome").asText());
        assertEquals(3, pedido.path("recebidas").asInt());
        assertEquals(1, pedido.path("invalidas").asInt());
        JsonNode primeira = pedido.path("linhas").get(0);
        // O ClienteValidacaoService ja padronizou antes de enviar.
        assertEquals("Ana Souza", primeira.path("consultor").asText());
        assertEquals("Indústria", primeira.path("segmento").asText());
        assertEquals("A", primeira.path("nivelCliente").asText());
        assertEquals("SP", primeira.path("uf").asText());
        assertEquals("2025-01-15", primeira.path("dataContratacao").asText());
    }

    @Test
    void erroDoPythonChegaNaTelaComOMotivo() throws Exception {
        statusResposta = 500;
        corpoResposta = """
            {"detail": "Falha no ETL: banco fora do ar"}
            """;

        mvc.perform(post("/api/uploads/validadas").header("Authorization", login())
                        .contentType(MediaType.APPLICATION_JSON).content(LOTE))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensagem").value("O serviço Python respondeu 500: Falha no ETL: banco fora do ar"));
    }

    @Test
    void paginaDeErroDaHospedagemViraUmaFraseCurta() throws Exception {
        // O que o Render devolve quando o Python esta fora do ar: HTML, nao JSON.
        statusResposta = 502;
        corpoResposta = """
            <!DOCTYPE html><html><head><title>502</title></head>
            <body><h1>Bad Gateway</h1><div>This service is currently unavailable.</div></body></html>
            """;

        mvc.perform(post("/api/uploads/validadas").header("Authorization", login())
                        .contentType(MediaType.APPLICATION_JSON).content(LOTE))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.mensagem").value("O serviço Python não conseguiu processar o envio (HTTP 502). "
                        + "Se ele estiver ligando, tente novamente em alguns minutos."));
    }

    @Test
    void linhaInvalidaNemChegaAoPython() throws Exception {
        String loteRuim = LOTE.replace("\"faturamentoAnual\": 420000", "\"faturamentoAnual\": -10");

        mvc.perform(post("/api/uploads/validadas").header("Authorization", login())
                        .contentType(MediaType.APPLICATION_JSON).content(loteRuim))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").value("DADOS_INVALIDOS"));

        assertNull(corpoRecebido);
    }

    @Test
    void semLoginNaoEnvia() throws Exception {
        mvc.perform(post("/api/uploads/validadas").contentType(MediaType.APPLICATION_JSON).content(LOTE))
                .andExpect(status().isUnauthorized());
        assertNull(corpoRecebido);
    }
}
