package br.senai.ctiinsights.dto;

import br.senai.ctiinsights.domain.UploadLote;
import java.time.LocalDateTime;

/** Um lote (planilha enviada) como a tela mostra: nome, data, status e totais. */
public record LoteResponse(
        Long id,
        String arquivoNome,
        LocalDateTime enviadoEm,
        String status,
        int totalLinhas,
        int linhasValidas,
        int linhasInvalidas,
        String mensagem) {

    public static LoteResponse de(UploadLote lote) {
        return new LoteResponse(lote.getId(), lote.getArquivoNome(), lote.getEnviadoEm(), lote.getStatus(),
                lote.getTotalLinhas(), lote.getLinhasValidas(), lote.getLinhasInvalidas(), lote.getMensagem());
    }
}
