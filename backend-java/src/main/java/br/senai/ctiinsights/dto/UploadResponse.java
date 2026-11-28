package br.senai.ctiinsights.dto;

/**
 * Resultado do envio, exibido na tela de upload.
 * Os totais sao os que o Python devolveu depois de gravar o lote no banco.
 */
public record UploadResponse(
        Long loteId,
        String arquivo,
        int linhasRecebidas,
        int clientesGravados,
        int contratosGravados,
        int insightsGerados,
        int linhasRecusadasNoPython,
        long duracaoMs) {
}
