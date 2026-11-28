package br.senai.ctiinsights.dto;

import br.senai.ctiinsights.domain.LoteImportacao;
import java.time.Instant;

public record LoteResumo(Long id, String arquivo, Instant processadoEm, int linhasRecebidas,
        int linhasProcessadas) {
    public static LoteResumo de(LoteImportacao lote) {
        return new LoteResumo(lote.getId(), lote.getArquivo(), lote.getProcessadoEm(),
                lote.getLinhasRecebidas(), lote.getLinhasProcessadas());
    }
}
