package br.senai.ctiinsights.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.PositiveOrZero;
import java.util.List;

/**
 * O que o Pinia envia para POST /api/uploads/validadas: as linhas que passaram
 * na validacao da tela, mais os totais da planilha para o relatorio de qualidade.
 *
 * O @Valid na lista confere cada ClienteDTO com as mesmas regras da aula 10.
 */
public record LoteRequest(
        @NotBlank(message = "Informe o nome do arquivo")
        String arquivoNome,

        // Total de linhas da planilha (boas + ruins).
        @PositiveOrZero(message = "O total de linhas não pode ser negativo")
        int recebidas,

        // Linhas que o Pinia barrou: elas nao vem na lista, so a contagem.
        @PositiveOrZero(message = "O total de linhas inválidas não pode ser negativo")
        int invalidas,

        @NotEmpty(message = "Nenhuma linha válida foi enviada")
        List<@Valid ClienteDTO> linhas) {
}
