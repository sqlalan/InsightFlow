package br.senai.ctiinsights.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDateTime;

/**
 * Resposta de GET /api/dashboard: { lote, geradoEm, estatisticas }.
 *
 * "estatisticas" e o JSON que o Python gravou em estatistica_lote, repassado
 * como esta (resumo, porSegmento, porNivel...). Fica null se o lote deu ERRO
 * ou ainda esta PROCESSANDO.
 */
public record DashboardResponse(LoteResponse lote, LocalDateTime geradoEm, JsonNode estatisticas) {
}
