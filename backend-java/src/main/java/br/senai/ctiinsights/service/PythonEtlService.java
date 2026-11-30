package br.senai.ctiinsights.service;

import br.senai.ctiinsights.dto.ClienteDTO;
import br.senai.ctiinsights.exception.AnaliseException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * A PONTE entre o Java e o Python (aula de FastAPI).
 *
 * Spring e Python sao dois programas separados (no deploy, dois servidores na
 * Azure). O Java monta um JSON com as linhas validas e faz um POST HTTP no
 * endereco do Python (ETL_URL). Quem limpa, calcula e grava no banco e o Python;
 * esta classe nao calcula nada.
 */
@Service
public class PythonEtlService {

    private final String url;
    private final String chave;
    private final ObjectMapper json;
    // HttpClient ja vem no Java 11+: nada para instalar. Espera ate 10 s para conectar.
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public PythonEtlService(@Value("${etl.url}") String url,      // ex.: http://localhost:8000/etl
                            @Value("${etl.key:}") String chave,   // a mesma ETL_API_KEY do Python
                            ObjectMapper json) {                  // o conversor de JSON do Spring
        this.url = url.trim();
        this.chave = chave.trim();
        this.json = json;
    }

    /** Envia o lote e espera o Python terminar. Devolve o que ele gravou no banco. */
    public ResultadoEtl enviar(String arquivoNome, int recebidas, int invalidas, List<ClienteDTO> linhas) {
        // O "pedido" e uma caixa: o Java coloca as informacoes dentro e manda pelo correio (HTTP).
        Map<String, Object> pedido = new LinkedHashMap<>();
        pedido.put("arquivoNome", arquivoNome);   // nome da planilha
        pedido.put("recebidas", recebidas);       // total de linhas (boas + ruins)
        pedido.put("invalidas", invalidas);       // linhas com erro, que NAO vao
        pedido.put("linhas", linhas);             // so as linhas validas

        try {
            HttpRequest.Builder requisicao = HttpRequest.newBuilder(URI.create(url))
                    // O plano gratis da Azure "dorme": o primeiro pedido pode demorar.
                    .timeout(Duration.ofMinutes(5))
                    .header("Content-Type", "application/json; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(json.writeValueAsBytes(pedido)));
            if (!chave.isEmpty()) {
                requisicao.header("X-ETL-Key", chave);  // a "senha" combinada entre Java e Python
            }

            HttpResponse<String> resposta = http.send(requisicao.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resposta.statusCode() != 200) {
                throw new AnaliseException(mensagemDeErro(resposta.statusCode(), resposta.body()));
            }
            return json.readValue(resposta.body(), ResultadoEtl.class);
        } catch (IOException e) {
            throw new AnaliseException("Não foi possível falar com o serviço Python em " + url
                    + ". Ele está ligado? (uvicorn api:app --port 8000)", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AnaliseException("O envio ao serviço Python foi interrompido.", e);
        }
    }

    /**
     * O erro que aparece na tela.
     *
     * Quando o erro vem do FastAPI, ele chega em JSON: {"detail": "..."}. Quando o
     * Python nem chegou a responder (desligado, ligando ou sem memoria), quem responde
     * e a hospedagem, com uma pagina HTML enorme (ex.: "502 Bad Gateway" do Render).
     * Essa pagina nao serve para quem esta usando o sistema: no lugar dela vai uma frase curta.
     */
    private String mensagemDeErro(int status, String corpo) {
        try {
            JsonNode detalhe = json.readTree(corpo).path("detail");
            if (detalhe.isTextual()) {
                return "O serviço Python respondeu " + status + ": " + detalhe.asText();
            }
        } catch (IOException e) {
            // nao e JSON: cai na frase curta abaixo
        }
        return "O serviço Python não conseguiu processar o envio (HTTP " + status + "). "
                + "Se ele estiver ligando, tente novamente em alguns minutos.";
    }

    /** Resposta do POST /etl: {"ok": true, "loteId": 1, "clientes": 32, ...}. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ResultadoEtl(boolean ok, Long loteId, int clientes, int contratos, int insights, int recusadas) {
    }
}
