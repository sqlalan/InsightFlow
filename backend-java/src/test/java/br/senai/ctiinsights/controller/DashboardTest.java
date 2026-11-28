package br.senai.ctiinsights.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * GET /api/dashboard e /api/dashboard/lotes.
 * O teste faz o papel do Python: grava o lote e o JSON direto nas tabelas.
 */
@SpringBootTest(properties = {"auth.admin-email=admin@example.com", "auth.admin-password=SenhaTeste123!"})
@ActiveProfiles("local")
@AutoConfigureMockMvc
class DashboardTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void limpar() {
        jdbc.update("DELETE FROM estatistica_lote");
        jdbc.update("UPDATE cliente SET lote_id = NULL");
        jdbc.update("DELETE FROM upload_lote");
    }

    private String login() throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"email":"admin@example.com","password":"SenhaTeste123!","remember":false}
                            """))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(json).path("token").asText();
    }

    /** Mesmo INSERT que o banco.py faz no criar_lote. */
    private long gravarLote(String arquivo, String status) {
        jdbc.update("""
            INSERT INTO upload_lote (arquivo_nome, enviado_em, status, total_linhas, linhas_validas,
                                     linhas_invalidas, linhas_com_aviso, mensagem)
            VALUES (?, ?, ?, 36, 32, 4, 0, ?)
            """, arquivo, LocalDateTime.now(), status, "ERRO".equals(status) ? "Falha no ETL: teste" : "ok");
        return jdbc.queryForObject("SELECT MAX(id) FROM upload_lote", Long.class);
    }

    @Test
    void semNenhumLoteResponde404ComExplicacao() throws Exception {
        mvc.perform(get("/api/dashboard").header("Authorization", login()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem").value(
                        "Nenhuma planilha foi processada ainda. Envie uma planilha para ver os gráficos."));
    }

    @Test
    void mostraOUltimoLoteProcessadoComOJsonDoPython() throws Exception {
        long processado = gravarLote("modelo.xlsx", "PROCESSADO");
        jdbc.update("INSERT INTO estatistica_lote (lote_id, gerado_em, resultado) VALUES (?, ?, ?)",
                processado, LocalDateTime.now(), """
                    {"resumo": {"totalClientes": 32, "media": 2261250.0},
                     "porSegmento": [{"segmento": "Comércio", "clientes": 8}]}
                    """);
        gravarLote("ruim.xlsx", "ERRO");   // mais novo, mas deu erro: nao entra no padrao

        String token = login();
        mvc.perform(get("/api/dashboard").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lote.id").value(processado))
                .andExpect(jsonPath("$.lote.status").value("PROCESSADO"))
                .andExpect(jsonPath("$.estatisticas.resumo.totalClientes").value(32))
                .andExpect(jsonPath("$.estatisticas.porSegmento[0].segmento").value("Comércio"));

        mvc.perform(get("/api/dashboard/lotes").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status").value("ERRO"));
    }

    @Test
    void loteComErroVemSemEstatisticasEComOMotivo() throws Exception {
        long erro = gravarLote("ruim.xlsx", "ERRO");

        mvc.perform(get("/api/dashboard").param("loteId", String.valueOf(erro)).header("Authorization", login()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lote.mensagem").value("Falha no ETL: teste"))
                .andExpect(jsonPath("$.estatisticas").doesNotExist());
    }

    @Test
    void loteInexistenteResponde404() throws Exception {
        mvc.perform(get("/api/dashboard").param("loteId", "999").header("Authorization", login()))
                .andExpect(status().isNotFound());
    }
}
