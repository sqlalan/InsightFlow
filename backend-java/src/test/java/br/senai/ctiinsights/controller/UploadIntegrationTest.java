package br.senai.ctiinsights.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {"auth.admin-email=admin@example.com", "auth.admin-password=SenhaTeste123!",
        "analytics.python.executable=${INSIGHTFLOW_PYTHON_TEST:python}",
        "analytics.etl-base-url=${INSIGHTFLOW_ETL_TEST_URL:}", "analytics.etl-api-key=${INSIGHTFLOW_ETL_TEST_KEY:}",
        "analytics.upload-dir=target/test-uploads", "analytics.python.output=target/test-analytics"})
@ActiveProfiles("local")
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "INSIGHTFLOW_PYTHON_TEST", matches = ".+")
class UploadIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    void importarPlanilhaRealEReimportarSemDuplicarClientes() throws Exception {
        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@example.com\",\"password\":\"SenhaTeste123!\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String token = "Bearer " + mapper.readTree(login).path("token").asText();
        byte[] bytes = Files.readAllBytes(Path.of("../analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx"));
        MockMultipartFile file = new MockMultipartFile("arquivo", "modelo.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", bytes);
        String result = mvc.perform(multipart("/api/planilhas").file(file).header("Authorization", token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        var primeiraImportacao = mapper.readTree(result);
        long primeiroLote = primeiraImportacao.path("loteId").asLong();
        long count = primeiraImportacao.path("clientesImportados").asLong();
        assertTrue(primeiroLote > 0, result);
        assertTrue(count > 0, result);
        mvc.perform(get("/api/indicadores").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalClientes").value(count));
        String segundoEnvio = mvc.perform(multipart("/api/planilhas").file(file)
                        .param("arquivoOriginal", "revisao.csv").param("linhasForaDoEnvio", "3")
                        .header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.clientesImportados").value(0))
                .andExpect(jsonPath("$.clientesAtualizados").value(count))
                .andExpect(jsonPath("$.contratosImportados").value(0))
                .andReturn().getResponse().getContentAsString();
        long segundoLote = mapper.readTree(segundoEnvio).path("loteId").asLong();
        assertTrue(segundoLote > primeiroLote);
        var invalido = new MockMultipartFile("arquivo", "invalido.xlsx", "application/octet-stream", new byte[]{1, 2});
        mvc.perform(multipart("/api/planilhas").file(invalido).header("Authorization", token))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/dashboard/lotes")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/dashboard/lotes").header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(segundoLote))
                .andExpect(jsonPath("$[0].arquivo").value("revisao.csv"))
                .andExpect(jsonPath("$[0].linhasRecebidas").value(primeiraImportacao.path("linhasLidas").asInt() + 3));
        String detalhes = mvc.perform(get("/api/dashboard/lotes/{id}", segundoLote).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resultado.qualidade.foraDoEnvio").value(3))
                .andExpect(jsonPath("$.resultado.contratos").isNotEmpty())
                .andExpect(jsonPath("$.resultado.indicadores.totalClientes").value(count))
                .andReturn().getResponse().getContentAsString();
        var cliente = mapper.readTree(detalhes).path("resultado").path("clientes").get(0);
        String nivelOriginal = cliente.path("nivel").asText();
        String nivelAlterado = nivelOriginal.equals("A") ? "B" : "A";
        mvc.perform(patch("/api/clientes/{id}/nivel", cliente.path("id").asLong()).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nivel\":\"" + nivelAlterado + "\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/dashboard/lotes/{id}", primeiroLote).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.resultado.clientes[0].nivel").value(nivelOriginal));
        mvc.perform(get("/api/dashboard/lotes/{id}", segundoLote).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.resultado.clientes[0].nivel").value(nivelOriginal));
        mvc.perform(get("/api/dashboard/lotes/{id}", segundoLote + 1).header("Authorization", token))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/insights").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/api/telemetria").header("Authorization", token)).andExpect(status().isOk());
    }
}
